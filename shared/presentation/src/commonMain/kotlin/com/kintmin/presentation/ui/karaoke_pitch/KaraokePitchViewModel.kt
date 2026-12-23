package com.kintmin.presentation.ui.karaoke_pitch

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.audio_track.usecase.FetchAudioMediaDetailFlowUseCase
import com.kintmin.domain.karaoke_pitch.model.KaraokePitchException
import com.kintmin.domain.karaoke_pitch.model.KaraokePitchProgress
import com.kintmin.domain.karaoke_pitch.model.KaraokePitchStatus
import com.kintmin.domain.karaoke_pitch.model.PitchNoteSheet
import com.kintmin.domain.karaoke_pitch.usecase.AnalyzeKaraokePitchUseCase
import com.kintmin.domain.karaoke_pitch.usecase.GetKaraokePitchStatusUseCase
import com.kintmin.domain.lyrics.usecase.GetParsedLyricsUseCase
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.port.playback.KaraokePlayer
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.ui.karaoke_pitch.KaraokePitchUiState.Failure
import com.kintmin.presentation.ui.karaoke_pitch.KaraokePitchUiState.Phase
import com.kintmin.presentation.ui.karaoke_pitch.navigation.KaraokePitchScreenRoute
import com.kintmin.presentation.ui.karaoke_pitch_edit.navigation.KaraokePitchEditScreenRoute
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

/**
 * 분석과 재생은 편집본이 있어도 원본으로 한다. 가사의 시각이 원본 기준이라 편집본에 겹치면 어긋난다.
 */
class KaraokePitchViewModel(
    savedStateHandle: SavedStateHandle,
    private val fetchAudioMediaDetailFlowUseCase: FetchAudioMediaDetailFlowUseCase,
    private val getParsedLyricsUseCase: GetParsedLyricsUseCase,
    private val getKaraokePitchStatusUseCase: GetKaraokePitchStatusUseCase,
    private val analyzeKaraokePitchUseCase: AnalyzeKaraokePitchUseCase,
    private val karaokePlayer: KaraokePlayer,
    private val playbackController: PlaybackController,
) : ViewModel() {

    private val audioMediaId = savedStateHandle.toRoute<KaraokePitchScreenRoute>().audioMediaId
    private var audioFileFullPath: String? = null
    private var analyzeJob: Job? = null
    private var hasStartedPlayback = false

    private val _uiState = MutableStateFlow(KaraokePitchUiState.getEmpty())
    val uiState: StateFlow<KaraokePitchUiState> = _uiState.asStateFlow()

    private val eventChannel = Channel<KaraokePitchEvent>(Channel.BUFFERED)
    val eventFlow: Flow<KaraokePitchEvent> = eventChannel.receiveAsFlow()

    init {
        karaokePlayer.setGuideVolume(KaraokePitchUiState.DEFAULT_GUIDE_VOLUME)
        viewModelScope.launch {
            fetchAudioMediaDetailFlowUseCase(audioMediaId)
                .map { aggregates -> aggregates.firstOrNull()?.audioMedia }
                .filterNotNull()
                .distinctUntilChanged { old, new -> !old.audioFile.isReplacedBy(new.audioFile) }
                .collect(::load)
        }
        viewModelScope.launch { pollPosition() }
    }

    private val intents = Channel<KaraokePitchIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: KaraokePitchIntent) {
        intents.trySend(intent)
    }

    private fun handleIntent(intent: KaraokePitchIntent) {
        when (intent) {
            KaraokePitchIntent.OnClickAnalyze -> analyze()

            KaraokePitchIntent.OnClickCancelAnalysis -> viewModelScope.launch {
                _uiState.update { it.copy(phase = Phase.Loading) }
                analyzeJob?.cancelAndJoin()
                refreshStatus()
            }

            KaraokePitchIntent.OnClickPlayPause -> togglePlayback()

            is KaraokePitchIntent.OnSeek -> {
                val positionMs = intent.positionMs.coerceIn(0, _uiState.value.durationMs)
                if (hasStartedPlayback) karaokePlayer.seekTo(positionMs)
                _uiState.update { it.copy(positionMs = positionMs) }
            }

            is KaraokePitchIntent.OnChangeGuideVolume -> {
                karaokePlayer.setGuideVolume(intent.volume)
                _uiState.update { it.copy(guideVolume = intent.volume) }
            }

            is KaraokePitchIntent.OnChangeOriginalVolume -> {
                karaokePlayer.setOriginalVolume(intent.volume)
                _uiState.update { it.copy(originalVolume = intent.volume) }
            }

            KaraokePitchIntent.OnClickNoteEdit -> {
                // 편집 화면이 자기 재생기로 원곡을 다시 튼다. 두 소리가 겹치면 고칠 음을 들을 수 없다.
                pause()
                val state = _uiState.value
                val route = KaraokePitchEditScreenRoute(
                    audioMediaId = audioMediaId,
                    positionMs = state.positionMs,
                    guideVolume = state.guideVolume,
                    originalVolume = state.originalVolume,
                )
                viewModelScope.launch { eventChannel.send(KaraokePitchEvent.NavigateToNoteEdit(route)) }
            }

            KaraokePitchIntent.OnResume -> {
                if (_uiState.value.phase is Phase.Analyzed) viewModelScope.launch { refreshStatus() }
            }
        }
    }

    /** 여는 동안 원본이 다른 소리로 바뀌면 다시 불린다. 옛 소리를 분석하던 것은 버린다. */
    private suspend fun load(audioMedia: AudioMedia) {
        pause()
        hasStartedPlayback = false
        analyzeJob?.cancelAndJoin()
        audioFileFullPath = audioMedia.audioFile.location
        val lyrics = audioMedia.lyricFileFullPath
            ?.let { getParsedLyricsUseCase(it) }
            .orEmpty()
            .filter { it.timeMs != null && it.text.isNotBlank() }
        _uiState.update {
            it.copy(
                title = audioMedia.name,
                durationMs = audioMedia.audioDuration?.inWholeMilliseconds ?: 0,
                positionMs = 0,
                lyrics = lyrics,
                hasLyricsFile = audioMedia.lyricFileFullPath != null,
            )
        }
        refreshStatus()
    }

    private suspend fun refreshStatus() {
        val phase = try {
            when (val status = getKaraokePitchStatusUseCase(audioMediaId)) {
                is KaraokePitchStatus.Analyzed -> Phase.Analyzed(status.notes).also { karaokePlayer.setNotes(status.notes) }
                is KaraokePitchStatus.NotAnalyzed -> Phase.NotAnalyzed(status.downloadBytes)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            e.toFailedPhase()
        }
        _uiState.update { it.withPhase(phase) }
    }

    private fun analyze() {
        val path = audioFileFullPath ?: return
        if (analyzeJob?.isActive == true) return
        // 다시 분석하는 동안 바뀔 음표로 가이드음을 내지 않는다
        pause()
        analyzeJob = viewModelScope.launch {
            _uiState.update { it.copy(phase = Phase.Analyzing(progress = null)) }
            try {
                analyzeKaraokePitchUseCase(audioMediaId, path).conflate().collect { progress ->
                    val phase = if (progress is KaraokePitchProgress.Done) Phase.Analyzed(progress.notes) else Phase.Analyzing(progress)
                    _uiState.update { it.withPhase(phase) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(phase = e.toFailedPhase()) }
            }
        }
    }

    private fun togglePlayback() {
        val path = audioFileFullPath ?: return
        val state = _uiState.value
        if (karaokePlayer.isPlaying) {
            pause()
            return
        }
        // 끝에서 다시 누르면 처음부터 듣는 것으로 본다.
        val startAtMs = state.positionMs.takeIf { it < state.durationMs - RESTART_NEAR_END_MS } ?: 0L
        // 메인 재생과 겹치면 가이드음을 따라 부를 수 없다.
        if (playbackController.isPlaying) playbackController.pause()
        karaokePlayer.play(path, state.notes, startAtMs)
        hasStartedPlayback = true
        _uiState.update { it.copy(isPlaying = true, positionMs = startAtMs) }
    }

    /** 위치는 폴링 간격만큼 늦으므로 멈춘 자리를 재생기에서 직접 읽는다. */
    private fun pause() {
        if (!karaokePlayer.isPlaying) return
        val positionMs = karaokePlayer.currentPositionMs
        karaokePlayer.pause()
        _uiState.update { it.copy(isPlaying = false, positionMs = positionMs ?: it.positionMs) }
    }

    private suspend fun pollPosition() {
        while (true) {
            if (_uiState.value.isPlaying) {
                val isPlaying = karaokePlayer.isPlaying
                val positionMs = karaokePlayer.currentPositionMs
                _uiState.update { it.copy(isPlaying = isPlaying, positionMs = positionMs ?: it.positionMs) }
            }
            delay(POSITION_POLLING_INTERVAL)
        }
    }

    private fun Exception.toFailedPhase(): Phase.Failed = when (this) {
        is KaraokePitchException.UnsupportedDevice -> Phase.Failed(Failure.UnsupportedDevice)
        is KaraokePitchException.DownloadFailed -> Phase.Failed(Failure.Download)
        is KaraokePitchException.IntegrityMismatch -> Phase.Failed(Failure.Integrity)
        is KaraokePitchException.DecodeFailed -> Phase.Failed(Failure.Decode)
        is KaraokePitchException.NoVoice -> Phase.Failed(Failure.NoVoice)
        else -> Phase.Failed(Failure.Unknown, detail = message)
    }

    override fun onCleared() {
        karaokePlayer.release()
        super.onCleared()
    }

    private companion object {
        val POSITION_POLLING_INTERVAL = 100.milliseconds
        const val RESTART_NEAR_END_MS = 500L
    }

    /** 곡 길이를 모르면 음표가 나온 뒤에야 길이를 안다. */
    private fun KaraokePitchUiState.withPhase(phase: Phase): KaraokePitchUiState =
        copy(phase = phase, durationMs = PitchNoteSheet.durationMsOf(durationMs, (phase as? Phase.Analyzed)?.notes.orEmpty()))
}
