package com.kintmin.presentation.ui.playlist_detail.list

import com.kintmin.log.AppLog
import com.kintmin.log.model.ErrorLog
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kintmin.domain.audio_media.usecase.CheckAudioPlayableUseCase
import com.kintmin.domain.audio_media.usecase.DeleteAudioMediaListUseCase
import com.kintmin.domain.audio_track.usecase.DeleteAudioTrackListUseCase
import com.kintmin.domain.audio_track.usecase.FetchAudioMediaListFlowUseCase
import com.kintmin.domain.audio_track.usecase.UpdateTrackSequenceUseCase
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.port.playback.MediaControlData
import com.kintmin.presentation.extension.matchKorean
import com.kintmin.presentation.extension.toKoreanParts
import com.kintmin.presentation.ui.playlist_detail.navigation.PlaylistDetailScreenRoute
import com.kintmin.presentation.util.Debounce
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PlaylistDetailListViewModel constructor(
    savedStateHandle: SavedStateHandle,
    private val fetchAudioMediaListFlowUseCase: FetchAudioMediaListFlowUseCase,
    private val deleteAudioTrackListUseCase: DeleteAudioTrackListUseCase,
    private val deleteAudioMediaListUseCase: DeleteAudioMediaListUseCase,
    private val updateTrackSequenceUseCase: UpdateTrackSequenceUseCase,
    private val playbackController: PlaybackController,
    private val checkAudioPlayableUseCase: CheckAudioPlayableUseCase,
    private val appLog: AppLog,
) : ViewModel() {

    private val playlistId = savedStateHandle.toRoute<PlaylistDetailScreenRoute>().playlistId

    private val eventChannel = Channel<PlaylistDetailListEvent>(Channel.BUFFERED)
    val eventFlow: Flow<PlaylistDetailListEvent> = eventChannel.receiveAsFlow()

    private val changeSearchTextDebounce = Debounce(200L)
    private val _searchText = MutableStateFlow("")

    // 재생 큐 소스 — 필터링과 무관하게 항상 플레이리스트 전체 데이터
    // null 은 아직 DB 에서 읽지 않았다는 뜻이다.
    private val fullAudioListFlow: StateFlow<List<PlaylistDetailListItemUiState>?> =
        fetchAudioMediaListFlowUseCase(playlistId).map { list -> list.map { it.toPlaylistDetailListItemUiState() } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // 화면 표시용 — 검색어로 실시간 필터링
    val uiState: StateFlow<PlaylistDetailListUiState> =
        combine(fullAudioListFlow, _searchText) { list, searchText ->
            // 곡마다 다시 분해하면 곡 수만큼 곱해진다.
            val queryParts = searchText.toKoreanParts()
            PlaylistDetailListUiState(
                audioList = list.orEmpty().filter { it.searchParts.matchKorean(queryParts) },
                isLoaded = list != null,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlaylistDetailListUiState())

    private val intents = Channel<PlaylistDetailListIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: PlaylistDetailListIntent) { intents.trySend(intent) }

    private fun handleIntent(intent: PlaylistDetailListIntent) {
        when (intent) {
            is PlaylistDetailListIntent.OnChangeSearchText -> changeSearchText(intent.searchText)
            is PlaylistDetailListIntent.OnReorderAudioMedia -> {
                updateTrackSequence(intent.reorderData, intent.targetData)
            }
            is PlaylistDetailListIntent.OnClickAudioItem -> playAudioMedia(intent.data)
            is PlaylistDetailListIntent.OnClickShowDetailAudioMedia -> {
                triggerEvent(PlaylistDetailListEvent.NavigateToAudioDetailScreen(intent.data.id))
            }
            is PlaylistDetailListIntent.OnClickEditPlaylist -> {
                triggerEvent(PlaylistDetailListEvent.NavigateToPlaylistEditScreen(intent.data.id))
            }
            is PlaylistDetailListIntent.OnClickEditAudioMedia -> {
                triggerEvent(PlaylistDetailListEvent.NavigateToAudioEditScreen(intent.data.id))
            }
            is PlaylistDetailListIntent.OnClickRemoveFromPlaylist -> {
                removeFromPlaylist(intent.data.id)
            }
            is PlaylistDetailListIntent.OnClickDeleteAudioMedia -> deleteAudioMedia(intent.data)
        }
    }

    private fun deleteAudioMedia(data: PlaylistDetailListItemUiState) {
        viewModelScope.launch {
            deleteAudioMediaListUseCase(listOf(data.id), listOf(data.source))
        }
    }

    private fun updateTrackSequence(
        reorderData: PlaylistDetailListItemUiState,
        targetData: PlaylistDetailListItemUiState,
    ) {
        if (reorderData.id == targetData.id) return

        viewModelScope.launch {
            updateTrackSequenceUseCase(playlistId, reorderData.id, reorderData.sequence, targetData.sequence)
                .onFailure {
                    // 쓰기가 실패하면 DB 가 그대로라 Flow 가 재방출되지 않는다. 말해 주지 않으면
                    // 목록은 새 순서를, 재생 큐는 옛 순서를 쓴 채로 남는다.
                    triggerEvent(PlaylistDetailListEvent.ShowToast("순서를 저장하지 못했습니다. 잠시 뒤 다시 시도해 주세요."))
                }
        }
    }

    private fun changeSearchText(newSearchText: String) {
        viewModelScope.launch {
            changeSearchTextDebounce {
                _searchText.update { newSearchText }
            }
            // 지우는 것은 미루지 않는다. 미루면 빈 검색어와 걸러진 목록이 debounce 만큼
            // 어긋나, 곡이 있는 플레이리스트가 그 동안 "담긴 음원이 없습니다" 로 보인다.
            // 위에서 먼저 호출해 밀린 작업을 취소시킨 뒤라 되살아나지 않는다.
            if (newSearchText.isEmpty()) {
                _searchText.update { "" }
            }
        }
    }

    private fun removeFromPlaylist(audioMediaId: Int) {
        viewModelScope.launch {
            deleteAudioTrackListUseCase(playlistId, listOf(audioMediaId))
        }
    }

    // 직접 누른 곡은 건너뛰지 않는다. 큐에 넣기 전에 원본을 열어 보고 못 열면 알린다.
    private fun playAudioMedia(data: PlaylistDetailListItemUiState) {
        viewModelScope.launch {
            if (!checkAudioPlayableUseCase(data.id, data.playbackDeviceUri)) {
                eventChannel.send(PlaylistDetailListEvent.ShowAudioUnavailable(data.id, data.mediaName))
                return@launch
            }
            val id = data.id
            val mediaControlDataList = fullAudioListFlow.value.orEmpty().map {
                MediaControlData(
                    mediaId = it.id.toString(),
                    mediaFileUri = it.audioFileFullPath,
                    mediaTitle = it.mediaName,
                    mediaDescription = it.description,
                    mediaArtist = it.artist,
                    mediaDurationMs = it.audioDuration?.inWholeMilliseconds ?: 0L,
                    mediaArtworkFileUri = it.imageFileFullPath,
                )
            }
            playbackController.playFromPlaylist(playlistId, id, mediaControlDataList)
                .onFailure { appLog.sendErrorLog(ErrorLog("PlaylistDetailList", "재생 시작 실패: playlistId=$playlistId mediaId=$id", it)) }
        }
    }

    private fun triggerEvent(newEvent: PlaylistDetailListEvent) {
        viewModelScope.launch {
            eventChannel.send(newEvent)
        }
    }
}

