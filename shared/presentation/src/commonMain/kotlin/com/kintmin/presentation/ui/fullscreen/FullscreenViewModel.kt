package com.kintmin.presentation.ui.fullscreen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.app_setting.model.FullscreenLayout
import com.kintmin.domain.app_setting.usecase.FetchFullscreenLayoutFlowUseCase
import com.kintmin.domain.app_setting.usecase.UpdateFullscreenLayoutUseCase
import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.audio_track.usecase.FetchAudioMediaDetailFlowUseCase
import com.kintmin.domain.lyrics.model.LyricsLine
import com.kintmin.domain.lyrics.model.LyricsVariant
import com.kintmin.domain.lyrics.usecase.GetLyricsVariantUseCase
import com.kintmin.domain.lyrics.usecase.GetPlaybackLyricsUseCase
import com.kintmin.domain.lyrics.usecase.activeLyricIndex
import com.kintmin.domain.playlist.usecase.GetPlaylistUseCase
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.port.PlaybackController
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 손대지 않으면 조작부가 사라지기까지의 시간. */
internal val CHROME_HIDE_DELAY = 3.seconds

class FullscreenViewModel constructor(
    private val playbackController: PlaybackController,
    private val getPlaylistUseCase: GetPlaylistUseCase,
    private val fetchAudioMediaDetailFlowUseCase: FetchAudioMediaDetailFlowUseCase,
    private val getPlaybackLyricsUseCase: GetPlaybackLyricsUseCase,
    private val getLyricsVariantUseCase: GetLyricsVariantUseCase,
    fetchFullscreenLayoutFlowUseCase: FetchFullscreenLayoutFlowUseCase,
    private val updateFullscreenLayoutUseCase: UpdateFullscreenLayoutUseCase,
) : ViewModel() {

    private val eventChannel = Channel<FullscreenEvent>(Channel.BUFFERED)
    val eventFlow: Flow<FullscreenEvent> = eventChannel.receiveAsFlow()

    private val _uiState = MutableStateFlow(
        FullscreenUiState(
            coverImagePath = null,
            mediaId = null,
            isPlaying = playbackController.isPlaying,
            position = (playbackController.currentPosition ?: 0L).milliseconds,
            duration = (playbackController.playbackDuration ?: 0L).milliseconds,
            tracks = emptyList(),
            currentTrackIndex = -1,
            lyricLines = emptyList(),
            activeLyricIndex = -1,
            layout = FullscreenLayout.DEFAULT,
        )
    )
    val uiState: StateFlow<FullscreenUiState> = _uiState.asStateFlow()

    private var playlistId: Int? = null
    private var syncedLines: List<LyricsLine> = emptyList()
    private var isSeeking = false
    private var hideChromeJob: Job? = null

    init {
        viewModelScope.launch {
            fetchFullscreenLayoutFlowUseCase().collect { layout ->
                _uiState.update { it.copy(layout = layout) }
            }
        }
        observeLyrics()
        refresh()
        scheduleChromeHide()
    }

    private val intents = Channel<FullscreenIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: FullscreenIntent) { intents.trySend(intent) }

    private fun handleIntent(intent: FullscreenIntent) {
        when (intent) {
            FullscreenIntent.OnRefresh -> refresh()

            FullscreenIntent.OnTapEmptyArea -> {
                if (uiState.value.isEditing) return
                val show = !uiState.value.isChromeVisible
                _uiState.update { it.copy(isChromeVisible = show) }
                if (show) scheduleChromeHide() else hideChromeJob?.cancel()
            }

            FullscreenIntent.OnInteract -> {
                _uiState.update { it.copy(isChromeVisible = true) }
                scheduleChromeHide()
            }

            FullscreenIntent.OnClickPlayOrPause -> {
                if (playbackController.isPlaying) playbackController.pause() else playbackController.resume()
                _uiState.update { it.copy(isPlaying = playbackController.isPlaying) }
            }

            is FullscreenIntent.OnChangeSeek -> {
                isSeeking = true
                _uiState.update { it.copy(position = intent.seconds.toDouble().seconds) }
            }

            FullscreenIntent.OnFinishSeek -> {
                isSeeking = false
                playbackController.seek(uiState.value.position)
                refresh()
            }

            is FullscreenIntent.OnSelectTrack -> {
                if (intent.mediaId != uiState.value.mediaId) {
                    playbackController.clearRepeatRange()
                    playbackController.skipTo(intent.mediaId)
                }
                refresh()
            }

            FullscreenIntent.OnClickEdit -> {
                hideChromeJob?.cancel()
                _uiState.update { it.copy(isEditing = true, isChromeVisible = true) }
            }

            FullscreenIntent.OnClickEditDone -> {
                _uiState.update { it.copy(isEditing = false) }
                scheduleChromeHide()
            }

            is FullscreenIntent.OnTogglePin -> {
                _uiState.update {
                    val layout = it.layout
                    it.copy(
                        layout = when (intent.pin) {
                            FullscreenPin.LYRICS -> layout.copy(pinsLyrics = !layout.pinsLyrics)
                            FullscreenPin.PLAYBACK_BAR -> layout.copy(pinsPlaybackBar = !layout.pinsPlaybackBar)
                            FullscreenPin.DISC -> layout.copy(pinsDisc = !layout.pinsDisc)
                        },
                    )
                }
                saveLayout()
            }

            is FullscreenIntent.OnChangeLayout -> _uiState.update { it.copy(layout = intent.layout) }

            FullscreenIntent.OnFinishLayoutChange -> saveLayout()
        }
    }

    private fun scheduleChromeHide() {
        hideChromeJob?.cancel()
        hideChromeJob = viewModelScope.launch {
            delay(CHROME_HIDE_DELAY)
            if (!uiState.value.isEditing) _uiState.update { it.copy(isChromeVisible = false) }
        }
    }

    private fun saveLayout() {
        val layout = uiState.value.layout
        viewModelScope.launch {
            updateFullscreenLayoutUseCase(layout).onFailure {
                eventChannel.send(FullscreenEvent.ShowToast("배치를 저장하지 못했습니다."))
            }
        }
    }

    private fun refresh() {
        val playing = playbackController.playingMediaItem
        val mediaId = playing?.mediaId?.toIntOrNull()
        val positionMs = playbackController.currentPosition ?: 0L
        val isNewMedia = mediaId != uiState.value.mediaId
        // 새 곡의 가사는 곧 따로 읽힌다. 그사이 이전 곡 가사의 줄을 새 곡 위치로 짚지 않게 비운다.
        if (isNewMedia) syncedLines = emptyList()

        _uiState.update {
            it.copy(
                mediaId = mediaId,
                isPlaying = playbackController.isPlaying,
                position = if (isSeeking) it.position else positionMs.milliseconds,
                duration = (playing?.mediaDurationMs ?: 0L).milliseconds,
                lyricLines = if (isNewMedia) emptyList() else it.lyricLines,
                activeLyricIndex = activeLyricIndex(syncedLines, positionMs),
            )
        }
        if (isNewMedia) refreshTracks()

        val currentPlaylistId = playbackController.currentPlaylistId
        if (currentPlaylistId != playlistId) {
            playlistId = currentPlaylistId
            refreshCover(currentPlaylistId)
        }
    }

    private fun refreshTracks() {
        val order = playbackController.playOrder
        val tracks = order.mapNotNull { item ->
            val id = item.mediaId.toIntOrNull() ?: return@mapNotNull null
            FullscreenTrackUiState(id, item.mediaTitle, item.mediaArtist, item.mediaArtworkFileUri)
        }
        _uiState.update { state ->
            state.copy(tracks = tracks, currentTrackIndex = tracks.indexOfFirst { it.mediaId == state.mediaId })
        }
    }

    private fun refreshCover(playlistId: Int?) {
        if (playlistId == null) {
            _uiState.update { it.copy(coverImagePath = null) }
            return
        }
        viewModelScope.launch {
            val path = getPlaylistUseCase(playlistId).getOrNull()?.imageFileFullPath
            _uiState.update { it.copy(coverImagePath = path) }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeLyrics() {
        viewModelScope.launch {
            uiState.map { it.mediaId }
                .distinctUntilChanged()
                .flatMapLatest { mediaId ->
                    if (mediaId == null) flowOf(null) else fetchAudioMediaDetailFlowUseCase(mediaId)
                }
                .map { aggregates -> aggregates?.firstOrNull()?.audioMedia }
                .distinctUntilChanged { old, new ->
                    old?.lyricFileFullPath == new?.lyricFileFullPath &&
                        old?.editedAudioFileFullPath == new?.editedAudioFileFullPath
                }
                .collect { audioMedia -> loadLyrics(audioMedia) }
        }
    }

    private suspend fun loadLyrics(audioMedia: AudioMedia?) {
        val path = audioMedia?.lyricFileFullPath
        // 편집본이 있으면 타임코드가 떼어져 돌아오므로 싱크 없는 가사와 같이 비운다.
        val lines = if (audioMedia == null || path == null) emptyList() else getPlaybackLyricsUseCase(audioMedia)
        syncedLines = if (lines.any { it.timeMs != null }) lines else emptyList()
        val translation = if (syncedLines.isEmpty() || path == null) {
            null
        } else {
            getLyricsVariantUseCase(path, LyricsVariant.TRANSLATION).getOrNull()
        }
        val positionMs = playbackController.currentPosition ?: 0L
        _uiState.update {
            it.copy(
                lyricLines = syncedLines.mapIndexed { index, line ->
                    FullscreenLyricLineUiState(
                        text = line.text,
                        translation = translation?.getOrNull(index)?.text?.takeIf(String::isNotBlank),
                    )
                },
                activeLyricIndex = activeLyricIndex(syncedLines, positionMs),
            )
        }
    }
}
