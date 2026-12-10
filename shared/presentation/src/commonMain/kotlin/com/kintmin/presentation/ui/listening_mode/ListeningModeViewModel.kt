package com.kintmin.presentation.ui.listening_mode

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.app_setting.ListeningModeTexts
import com.kintmin.domain.app_setting.model.ListeningModeLayout
import com.kintmin.domain.app_setting.usecase.FetchListeningModeLayoutFlowUseCase
import com.kintmin.domain.app_setting.usecase.UpdateListeningModeLayoutUseCase
import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.audio_track.usecase.FetchAudioMediaDetailFlowUseCase
import com.kintmin.domain.listening_mode.usecase.EndListeningModeSessionUseCase
import com.kintmin.domain.listening_mode.usecase.StartListeningModeSessionUseCase
import com.kintmin.domain.lyrics.model.LyricsLine
import com.kintmin.domain.lyrics.model.LyricsVariant
import com.kintmin.domain.lyrics.usecase.GetLyricsVariantUseCase
import com.kintmin.domain.lyrics.usecase.GetPlaybackLyricsUseCase
import com.kintmin.domain.lyrics.usecase.activeLyricIndex
import com.kintmin.domain.playlist.usecase.GetPlaylistUseCase
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.DebugLog
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.platform.continueInBackgroundWhile
import com.kintmin.presentation.port.PlaybackController
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock

/** 손대지 않으면 조작부가 사라지기까지의 시간. */
internal val CHROME_HIDE_DELAY = 3.seconds

class ListeningModeViewModel constructor(
    private val playbackController: PlaybackController,
    private val getPlaylistUseCase: GetPlaylistUseCase,
    private val fetchAudioMediaDetailFlowUseCase: FetchAudioMediaDetailFlowUseCase,
    private val getPlaybackLyricsUseCase: GetPlaybackLyricsUseCase,
    private val getLyricsVariantUseCase: GetLyricsVariantUseCase,
    fetchListeningModeLayoutFlowUseCase: FetchListeningModeLayoutFlowUseCase,
    private val updateListeningModeLayoutUseCase: UpdateListeningModeLayoutUseCase,
    private val startListeningModeSessionUseCase: StartListeningModeSessionUseCase,
    private val endListeningModeSessionUseCase: EndListeningModeSessionUseCase,
    private val appLog: AppLog,
) : ViewModel() {

    private val eventChannel = Channel<ListeningModeEvent>(Channel.BUFFERED)
    val eventFlow: Flow<ListeningModeEvent> = eventChannel.receiveAsFlow()

    private val _uiState = MutableStateFlow(
        ListeningModeUiState(
            coverImagePath = null,
            mediaId = null,
            isPlaying = playbackController.isPlaying,
            duration = (playbackController.playbackDuration ?: 0L).milliseconds,
            tracks = emptyList(),
            currentTrackIndex = -1,
            lyricLines = emptyList(),
            activeLyricIndex = -1,
            layout = ListeningModeLayout.DEFAULT,
        )
    )
    val uiState: StateFlow<ListeningModeUiState> = _uiState.asStateFlow()

    private val _position = MutableStateFlow((playbackController.currentPosition ?: 0L).milliseconds)

    /** [uiState] 밖에 따로 낸다 — 폴링마다 바뀌어, 거기 두면 위치를 읽지 않는 곳까지 폴링마다 다시 구성된다. */
    val position: StateFlow<Duration> = _position.asStateFlow()

    private var playlistId: Int? = null
    private var syncedLines: List<LyricsLine> = emptyList()
    private var isSeeking = false
    private var hideChromeJob: Job? = null
    private val sessionMutex = Mutex()

    init {
        viewModelScope.launch {
            var isLoaded = false
            fetchListeningModeLayoutFlowUseCase().collect { layout ->
                // 편집 중에는 화면의 배치가 원본이다. 앞서 저장한 값이 늦게 돌아와 끄는 중인 것을 되돌리지 않게 한다.
                _uiState.update { if (isLoaded && it.isEditing) it else it.copy(layout = layout) }
                isLoaded = true
            }
        }
        observeLyrics()
        refresh()
        scheduleChromeHide()
    }

    private val intents = Channel<ListeningModeIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: ListeningModeIntent) { intents.trySend(intent) }

    private fun handleIntent(intent: ListeningModeIntent) {
        when (intent) {
            ListeningModeIntent.OnRefresh -> refresh()

            // 남기기와 지우기가 엇갈리면 가려진 뒤에 표식이 남아, 정상 종료가 비정상 종료로 올라간다.
            ListeningModeIntent.OnShown -> viewModelScope.launch {
                sessionMutex.withLock { startListeningModeSessionUseCase(Clock.System.now().toEpochMilliseconds()) }
            }

            // 화면을 나갈 때도 오므로 뷰모델이 곧 정리돼도, 앱이 내려가도 끝까지 지운다.
            ListeningModeIntent.OnHidden -> viewModelScope.launch(NonCancellable) {
                continueInBackgroundWhile { sessionMutex.withLock { endListeningModeSessionUseCase() } }
            }

            ListeningModeIntent.OnEffectUnavailable ->
                appLog.sendDebugLog(DebugLog(LogTag.LISTENING_MODE, "이펙트를 그릴 수 없어 표지만 띄움"))

            ListeningModeIntent.OnTapEmptyArea -> {
                if (uiState.value.isEditing) return
                val show = !uiState.value.isChromeVisible
                _uiState.update { it.copy(isChromeVisible = show) }
                if (show) scheduleChromeHide() else hideChromeJob?.cancel()
            }

            ListeningModeIntent.OnInteract -> {
                _uiState.update { it.copy(isChromeVisible = true) }
                scheduleChromeHide()
            }

            is ListeningModeIntent.OnChangeSeek -> {
                isSeeking = true
                _position.value = intent.seconds.toDouble().seconds
            }

            ListeningModeIntent.OnFinishSeek -> {
                isSeeking = false
                playbackController.seek(_position.value)
                refresh()
            }

            is ListeningModeIntent.OnSelectTrack -> {
                if (intent.mediaId != uiState.value.mediaId) {
                    playbackController.clearRepeatRange()
                    playbackController.skipTo(intent.mediaId)
                }
                refresh()
            }

            ListeningModeIntent.OnClickEdit -> {
                hideChromeJob?.cancel()
                _uiState.update { it.copy(isEditing = true, isChromeVisible = true) }
            }

            ListeningModeIntent.OnClickEditDone -> {
                _uiState.update { it.copy(isEditing = false) }
                scheduleChromeHide()
            }

            is ListeningModeIntent.OnTogglePin -> {
                val shown = uiState.value.layout.shown
                changeAndSave { it.copy(shown = if (intent.pin in shown) shown - intent.pin else shown + intent.pin) }
            }

            is ListeningModeIntent.OnSelectPlaybackBarStyle -> changeAndSave { it.copy(playbackBarStyle = intent.style) }

            is ListeningModeIntent.OnSelectEffects -> changeAndSave { it.copy(effects = intent.effects) }

            is ListeningModeIntent.OnAddText -> {
                val texts = uiState.value.layout.texts
                val added = ListeningModeTexts.add(texts, intent.content)
                if (added.size == texts.size) {
                    val message = if (texts.size >= ListeningModeTexts.MAX_COUNT) {
                        "글씨는 ${ListeningModeTexts.MAX_COUNT}개까지 넣을 수 있습니다."
                    } else {
                        "넣을 글씨를 적어 주세요."
                    }
                    eventChannel.trySend(ListeningModeEvent.ShowToast(message))
                    return
                }
                changeAndSave { it.copy(texts = added) }
                // 글씨를 누르면 고치고 지운다는 것은 보이지 않는다. 처음 넣은 그때 알린다.
                if (texts.isEmpty()) eventChannel.trySend(ListeningModeEvent.ShowToast("넣은 글씨를 누르면 고치거나 지울 수 있습니다."))
            }

            is ListeningModeIntent.OnEditText ->
                changeAndSave { it.copy(texts = ListeningModeTexts.edit(it.texts, intent.id, intent.content)) }

            is ListeningModeIntent.OnRemoveText ->
                changeAndSave { it.copy(texts = ListeningModeTexts.remove(it.texts, intent.id)) }

            is ListeningModeIntent.OnChangeLayout -> _uiState.update { it.copy(layout = intent.layout) }

            ListeningModeIntent.OnFinishLayoutChange -> saveLayout()
        }
    }

    private fun scheduleChromeHide() {
        hideChromeJob?.cancel()
        hideChromeJob = viewModelScope.launch {
            delay(CHROME_HIDE_DELAY)
            if (!uiState.value.isEditing) _uiState.update { it.copy(isChromeVisible = false) }
        }
    }

    private fun changeAndSave(transform: (ListeningModeLayout) -> ListeningModeLayout) {
        _uiState.update { it.copy(layout = transform(it.layout)) }
        saveLayout()
    }

    private fun saveLayout() {
        val layout = uiState.value.layout
        viewModelScope.launch {
            updateListeningModeLayoutUseCase(layout).onFailure {
                eventChannel.send(ListeningModeEvent.ShowToast("배치를 저장하지 못했습니다."))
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
                duration = (playing?.mediaDurationMs ?: 0L).milliseconds,
                lyricLines = if (isNewMedia) emptyList() else it.lyricLines,
                activeLyricIndex = activeLyricIndex(syncedLines, positionMs),
            )
        }
        // 곡 길이보다 먼저 내면 새 곡의 위치가 한 프레임 이전 곡 길이로 잘려 그려진다.
        if (!isSeeking) _position.value = positionMs.milliseconds
        // 같은 곡을 듣는 동안에도 섞기나 큐가 바뀔 수 있다. 같으면 상태가 바뀌지 않는다.
        refreshTracks()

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
            ListeningModeTrackUiState(id, item.mediaTitle, item.mediaArtist, item.mediaArtworkFileUri)
        }
        _uiState.update { state ->
            state.copy(tracks = tracks, currentTrackIndex = tracks.indexOfFirst { it.mediaId == state.mediaId })
        }
    }

    private fun refreshCover(playlistId: Int?) {
        if (playlistId == null) {
            _uiState.update { it.copy(coverImagePath = null, isCoverLoaded = true) }
            return
        }
        viewModelScope.launch {
            val path = getPlaylistUseCase(playlistId).getOrNull()?.imageFileFullPath
            _uiState.update { it.copy(coverImagePath = path, isCoverLoaded = true) }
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
                    ListeningModeLyricLineUiState(
                        text = line.text,
                        translation = translation?.getOrNull(index)?.text?.takeIf(String::isNotBlank),
                    )
                },
                activeLyricIndex = activeLyricIndex(syncedLines, positionMs),
            )
        }
    }
}
