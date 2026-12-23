package com.kintmin.presentation.ui.audio_edit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kintmin.domain.audio_edit.model.AudioEditTimeline
import com.kintmin.domain.audio_edit.model.AudioWaveform
import com.kintmin.domain.audio_edit.usecase.ExtractAudioWaveformUseCase
import com.kintmin.domain.audio_edit.usecase.FetchAudioEditTimelineUseCase
import com.kintmin.domain.audio_edit.usecase.MeasureAudioDurationUseCase
import com.kintmin.domain.audio_edit.usecase.ObserveAudioEditSavingUseCase
import com.kintmin.domain.audio_edit.usecase.ReleaseAudioEditSaveUseCase
import com.kintmin.domain.audio_edit.usecase.ReserveAudioEditSaveUseCase
import com.kintmin.domain.audio_edit.usecase.RevertAudioEditUseCase
import com.kintmin.domain.audio_edit.usecase.SaveAudioEditDraftUseCase
import com.kintmin.domain.audio_media.model.AudioFile
import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.audio_track.usecase.FetchAudioMediaDetailFlowUseCase
import com.kintmin.domain.lyrics.rule.LyricsFile
import com.kintmin.presentation.app_scope.NotificationNotice
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.port.playback.AudioPreviewPlayer
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.port.playback.toMediaControlData
import com.kintmin.presentation.port.background_work.StartAudioEditSave
import com.kintmin.presentation.ui.audio_edit.navigation.AudioEditScreenRoute
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

class AudioEditViewModel constructor(
    savedStateHandle: SavedStateHandle,
    private val fetchAudioMediaDetailFlowUseCase: FetchAudioMediaDetailFlowUseCase,
    private val extractAudioWaveformUseCase: ExtractAudioWaveformUseCase,
    private val fetchAudioEditTimelineUseCase: FetchAudioEditTimelineUseCase,
    private val measureAudioDurationUseCase: MeasureAudioDurationUseCase,
    observeAudioEditSavingUseCase: ObserveAudioEditSavingUseCase,
    private val reserveAudioEditSaveUseCase: ReserveAudioEditSaveUseCase,
    private val releaseAudioEditSaveUseCase: ReleaseAudioEditSaveUseCase,
    private val saveAudioEditDraftUseCase: SaveAudioEditDraftUseCase,
    private val revertAudioEditUseCase: RevertAudioEditUseCase,
    private val executeAudioEditSave: StartAudioEditSave,
    private val audioPreviewPlayer: AudioPreviewPlayer,
    private val playbackController: PlaybackController,
    private val notificationNotice: NotificationNotice,
) : ViewModel() {

    private companion object {

        /**
         * 파형 한 칸의 길이. 그릴 때 화면 폭에 맞춰 묶는다.
         * 최대 확대(화면 폭 1초)에서도 칸이 충분하고, 1시간짜리 음원도 7만 칸 정도라 가볍다.
         */
        const val WAVEFORM_BUCKET_MS = 50L
        const val MIN_WAVEFORM_BUCKET_COUNT = 400L
        const val MAX_WAVEFORM_BUCKET_COUNT = 100_000L

        val PREVIEW_POLLING_INTERVAL = 100.milliseconds
    }

    private val audioMediaId = savedStateHandle.toRoute<AudioEditScreenRoute>().audioMediaId

    private val eventChannel = Channel<AudioEditEvent>(Channel.BUFFERED)
    val eventFlow: Flow<AudioEditEvent> = eventChannel.receiveAsFlow()

    private val _uiState = MutableStateFlow(AudioEditUiState.getEmpty(audioMediaId))
    val uiState: StateFlow<AudioEditUiState> = _uiState.asStateFlow()

    /**
     * 원본 길이·편집 상태·파형을 불러온 원본. 저장 후 음원 정보가 다시 흘러와도 편집 중인 상태를 덮지 않게,
     * 원본이 다른 소리로 바뀔 때만 다시 불러온다.
     */
    private var loadedAudioFile: AudioFile? = null
    private var sourceJob: Job? = null

    init {
        collectAudioMedia()
        pollPreviewPosition()

        // 저장은 화면을 닫은 뒤에도 백그라운드에서 이어지므로, 다시 들어와도 저장 중이면 막는다
        observeAudioEditSavingUseCase(audioMediaId)
            .onEach { isSaving -> _uiState.update { it.copy(isSaving = isSaving) } }
            .launchIn(viewModelScope)
    }

    private fun collectAudioMedia() {
        viewModelScope.launch {
            fetchAudioMediaDetailFlowUseCase(audioMediaId)
                .map { it.firstOrNull()?.audioMedia }
                .distinctUntilChanged()
                .collect { audioMedia ->
                    if (audioMedia == null) return@collect
                    applyAudioMedia(audioMedia)
                }
        }
    }

    private fun applyAudioMedia(audioMedia: AudioMedia) {
        _uiState.update { state ->
            state.copy(
                audioMediaName = audioMedia.name,
                originAudioFileFullPath = audioMedia.audioFile.location,
                hasEditedAudio = audioMedia.editedAudioFileFullPath != null,
                // 싱크 가사(.lrc)만 편집으로 타임스탬프가 어긋난다
                hasSyncedLyrics = audioMedia.lyricFileFullPath?.let(LyricsFile::isSynced) == true,
            )
        }

        val loaded = loadedAudioFile
        if (loaded != null && !loaded.isReplacedBy(audioMedia.audioFile)) return
        loadedAudioFile = audioMedia.audioFile
        if (loaded != null) {
            sourceJob?.cancel()
            audioPreviewPlayer.pause()
            _uiState.update { it.copy(isLoading = true, waveform = AudioWaveform.EMPTY, selectedClipIndex = null) }
            eventChannel.trySend(AudioEditEvent.ShowToast("곡의 소리가 바뀌어 편집을 처음부터 시작합니다."))
        }
        loadSource(audioMedia)
    }

    /**
     * 실제 길이로 타임라인을 만들고, 편집본을 만든 적 있으면 그때의 편집 상태로 시작한다.
     *
     * 원본 상태가 잠깐 보였다가 바뀌지 않도록 다 불러온 뒤에 로딩을 끝낸다.
     * 파형은 따로 채워지므로 기다리지 않는다.
     */
    private fun loadSource(audioMedia: AudioMedia) {
        sourceJob = viewModelScope.launch {
            // DB 길이는 초 단위라 그대로 쓰면 끝 1초 미만을 편집할 수 없고, 길이가 없는 음원은 편집할 수 없다
            val originDurationMs = measureAudioDurationUseCase(audioMedia.audioFile.location).getOrNull()
                ?: audioMedia.audioDuration?.inWholeMilliseconds
                ?: 0L
            val initialTimeline = AudioEditTimeline.initial(originDurationMs)
            val savedTimeline = fetchAudioEditTimelineUseCase(audioMediaId)
                .getOrNull()
                // 복원·이전으로 온 배치는 다시 받은 원본과 길이가 몇 ms 어긋난다. 버리지 않고 새 길이 안으로 맞춘다
                ?.clampTo(originDurationMs)
                // 원본이 크게 짧아져 조각이 다 버려지면 화면에서 되돌릴 수단이 없다. 처음 상태로 연다
                ?.takeIf { it.clips.isNotEmpty() }

            val timeline = savedTimeline ?: initialTimeline
            _uiState.update { state ->
                state.copy(
                    timeline = timeline,
                    savedTimeline = timeline,
                    baselineMs = timeline.endMs / 2,
                    isLoading = false,
                )
            }

            if (audioMedia.audioFile.location.isNotBlank()) {
                extractWaveform(
                    audioFileFullPath = audioMedia.audioFile.location,
                    bucketCount = (originDurationMs / WAVEFORM_BUCKET_MS)
                        .coerceIn(MIN_WAVEFORM_BUCKET_COUNT, MAX_WAVEFORM_BUCKET_COUNT)
                        .toInt(),
                )
            }
        }
    }

    /** 긴 음원은 다 읽는 데 오래 걸려, 읽히는 대로 조금씩 파형을 채운다. */
    private suspend fun extractWaveform(audioFileFullPath: String, bucketCount: Int) {
        extractAudioWaveformUseCase(
            audioFileFullPath = audioFileFullPath,
            bucketCount = bucketCount,
        ).onEach { waveform ->
            _uiState.update { it.copy(waveform = waveform) }
        }.catch {
            // 파형이 없어도 시간으로 편집할 수 있으므로 화면은 계속 쓸 수 있게 둔다
            _uiState.update { it.copy(waveform = AudioWaveform.EMPTY) }
            eventChannel.send(AudioEditEvent.ShowToast("파형을 그리지 못했습니다. 시간으로 편집할 수 있습니다."))
        }.collect()
    }

    /**
     * 미리듣기선 갱신. 플레이어는 위치를 흘려보내지 않아 주기적으로 읽는다.
     * 재생이 끝나면 isPlaying이 false가 되어 미리듣기선도 사라진다. 기준선은 건드리지 않는다.
     */
    private fun pollPreviewPosition() {
        viewModelScope.launch {
            while (true) {
                val isPlaying = audioPreviewPlayer.isPlaying
                _uiState.update { state ->
                    state.copy(
                        isPreviewPlaying = isPlaying,
                        previewPositionMs = audioPreviewPlayer.currentPositionMs.takeIf { isPlaying },
                    )
                }
                delay(PREVIEW_POLLING_INTERVAL)
            }
        }
    }

    private val intents = Channel<AudioEditIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: AudioEditIntent) { intents.trySend(intent) }

    private fun handleIntent(intent: AudioEditIntent) {
        when (intent) {
            is AudioEditIntent.OnBaselineChanged -> updateBaseline(intent.ms)
            is AudioEditIntent.OnTimelineEndChanged -> updateTimeline { it.withEnd(intent.ms) }
            is AudioEditIntent.OnClipSelected -> _uiState.update { it.copy(selectedClipIndex = intent.index) }
            is AudioEditIntent.OnClipEdgeDragged -> updateTimeline {
                it.resizeEdge(index = intent.index, edge = intent.edge, toMs = intent.ms)
            }
            is AudioEditIntent.OnClipMoved -> updateTimeline {
                it.move(index = intent.index, toPositionMs = intent.positionMs)
            }
            AudioEditIntent.OnClickSplit -> splitAtBaseline()
            AudioEditIntent.OnClickMerge -> mergeAtBaseline()
            AudioEditIntent.OnClickDeleteClip -> deleteSelectedClip()
            AudioEditIntent.OnClickTogglePreview -> togglePreview()
            AudioEditIntent.OnConfirmOverwrite -> overwrite()
            is AudioEditIntent.OnSaveDraft -> saveDraft(intent.isExiting)
            AudioEditIntent.OnConfirmRevert -> revert()
            is AudioEditIntent.OnConfirmSaveAsNew -> saveAsNewMedia(intent.name)
        }
    }

    private fun updateBaseline(ms: Long) {
        _uiState.update { state ->
            state.copy(baselineMs = ms.coerceIn(0L, state.timeline.maxEndMs))
        }
    }

    private fun splitAtBaseline() {
        val state = _uiState.value
        if (!state.canSplit) return

        updateTimeline { it.split(state.baselineMs) }
        // 나누면 조각 index가 밀려 이전 선택이 다른 조각을 가리킬 수 있다
        _uiState.update { it.copy(selectedClipIndex = null) }
    }

    private fun mergeAtBaseline() {
        val state = _uiState.value
        if (!state.canMerge) return

        updateTimeline { it.merge(state.baselineMs) }
        // 합치면 조각 index가 당겨져 이전 선택이 다른 조각을 가리킬 수 있다
        _uiState.update { it.copy(selectedClipIndex = null) }
    }

    private fun deleteSelectedClip() {
        val index = _uiState.value.selectedClipIndex ?: return

        updateTimeline { it.delete(index) }
        _uiState.update { it.copy(selectedClipIndex = null) }
    }

    /** 타임라인이 바뀌면 미리듣기는 옛 조각을 재생하고 있으므로 멈춘다. */
    private fun updateTimeline(transform: (AudioEditTimeline) -> AudioEditTimeline) {
        audioPreviewPlayer.pause()
        _uiState.update { state -> state.copy(timeline = transform(state.timeline)) }
    }

    private fun togglePreview() {
        if (audioPreviewPlayer.isPlaying) {
            audioPreviewPlayer.pause()
            return
        }

        val state = _uiState.value
        val parts = state.timeline.toParts()
        if (parts.isEmpty()) return

        audioPreviewPlayer.play(
            audioFileFullPath = state.originAudioFileFullPath,
            parts = parts,
            // 기준선이 결과물 끝 뒤에 있으면 들을 것이 없으니 처음부터 들려준다
            startAtMs = state.baselineMs.takeIf { it < state.timeline.endMs } ?: 0L,
        )
    }

    private fun saveDraft(isExiting: Boolean) {
        val state = _uiState.value
        if (!state.canSaveDraft) return

        viewModelScope.launch {
            saveAudioEditDraftUseCase(audioMediaId = audioMediaId, timeline = state.timeline)
                .onSuccess {
                    _uiState.update { it.copy(savedTimeline = state.timeline) }
                    eventChannel.send(AudioEditEvent.ShowToast("임시 저장했습니다. 재생되는 음원은 그대로입니다."))
                    if (isExiting) eventChannel.send(AudioEditEvent.NavigateToBack)
                }
                .onFailure { eventChannel.send(AudioEditEvent.ShowToast("임시 저장하지 못했습니다.")) }
        }
    }

    private fun revert() {
        if (!_uiState.value.canRevert) return

        audioPreviewPlayer.pause()
        viewModelScope.launch {
            revertAudioEditUseCase(audioMediaId)
                .onSuccess { audioMedia ->
                    // 재생 큐는 틀었던 순간의 사본이라 직접 바꿔야 원본이 울린다
                    playbackController.tryReplaceMediaItem(
                        mediaId = audioMedia.id,
                        mediaItem = audioMedia.toMediaControlData(),
                    )
                    val original = AudioEditTimeline.initial(_uiState.value.originDurationMs)
                    _uiState.update {
                        it.copy(
                            timeline = original,
                            savedTimeline = original,
                            baselineMs = original.endMs / 2,
                            selectedClipIndex = null,
                        )
                    }
                    eventChannel.send(AudioEditEvent.ShowToast("원본으로 되돌렸습니다."))
                }
                .onFailure { eventChannel.send(AudioEditEvent.ShowToast("원본으로 되돌리지 못했습니다.")) }
        }
    }

    private fun overwrite() = enqueueSave { state ->
        executeAudioEditSave.overwrite(audioMediaId = audioMediaId, timeline = state.timeline)
    }

    private fun saveAsNewMedia(name: String) = enqueueSave { state ->
        executeAudioEditSave.saveAsNewMedia(audioMediaId = audioMediaId, timeline = state.timeline, name = name.trim())
    }

    /**
     * 렌더가 수십 초 걸려 백그라운드 작업에 맡기고 화면을 닫는다. 끝나면 알려준다.
     */
    private fun enqueueSave(enqueue: (AudioEditUiState) -> Result<Unit>) {
        val state = _uiState.value
        if (!state.canSave) return

        // 작업이 시작되기 전에도 중복 저장과 되돌리기를 막도록 맡기기 전에 저장 중으로 예약한다
        reserveAudioEditSaveUseCase(audioMediaId).onFailure { throwable ->
            viewModelScope.launch { eventChannel.send(AudioEditEvent.ShowToast(throwable.message.toString())) }
            return
        }

        audioPreviewPlayer.pause()
        enqueue(state)
            .onSuccess {
                notificationNotice.onResultWorkStarted()
                viewModelScope.launch {
                    eventChannel.send(AudioEditEvent.ShowToast("저장을 시작했어요. 완료되면 알려드릴게요."))
                    eventChannel.send(AudioEditEvent.NavigateToBack)
                }
            }
            .onFailure { throwable ->
                releaseAudioEditSaveUseCase(audioMediaId)
                viewModelScope.launch {
                    eventChannel.send(AudioEditEvent.ShowToast(throwable.message ?: "저장을 시작하지 못했습니다."))
                }
            }
    }

    override fun onCleared() {
        audioPreviewPlayer.release()
        super.onCleared()
    }
}
