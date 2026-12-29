package com.kintmin.presentation.ui.main.playlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.domain.playlist.model.PlaylistViewMode
import com.kintmin.domain.playlist.usecase.AddNewPlaylistUseCase
import com.kintmin.domain.playlist.usecase.DeletePlaylistUseCase
import com.kintmin.domain.playlist.usecase.FetchAllPlaylistFlowUseCase
import com.kintmin.domain.playlist.usecase.FetchDownloadTargetPlaylistsFlowUseCase
import com.kintmin.domain.playlist.usecase.FetchPlaylistViewModeFlowUseCase
import com.kintmin.domain.playlist.usecase.UpdatePlaylistSequenceUseCase
import com.kintmin.domain.playlist.usecase.UpdatePlaylistViewModeUseCase
import com.kintmin.domain.secret_mode.usecase.FetchSecretModeEnabledFlowUseCase
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.ui.listening_mode.entry.ListeningModeEntry
import com.kintmin.presentation.ui.listening_mode.entry.ListeningModeEntryResult
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlaylistViewModel constructor(
    fetchAllPlaylistFlowUseCase: FetchAllPlaylistFlowUseCase,
    fetchDownloadTargetPlaylistsFlowUseCase: FetchDownloadTargetPlaylistsFlowUseCase,
    fetchPlaylistViewModeFlowUseCase: FetchPlaylistViewModeFlowUseCase,
    fetchSecretModeEnabledFlowUseCase: FetchSecretModeEnabledFlowUseCase,
    private val listeningModeEntry: ListeningModeEntry,
    private val addNewPlaylistUseCase: AddNewPlaylistUseCase,
    private val deletePlaylistUseCase: DeletePlaylistUseCase,
    private val updatePlaylistSequenceUseCase: UpdatePlaylistSequenceUseCase,
    private val updatePlaylistViewModeUseCase: UpdatePlaylistViewModeUseCase,
) : ViewModel() {

    private val eventChannel = Channel<PlaylistEvent>(Channel.BUFFERED)
    val eventFlow = eventChannel.receiveAsFlow()

    private val isReorderBottomSheetVisible = MutableStateFlow(false)

    // 비어 있다고 숨기지 않는다. 숨기면 즐겨찾기로 가는 입구가 화면에서 사라지고,
    // 2열 격자에서 항목이 생겼다 없어질 때 뒤의 카드 위치가 통째로 밀린다.
    val uiState: StateFlow<PlaylistUiState> = combine(
        fetchAllPlaylistFlowUseCase(),
        fetchDownloadTargetPlaylistsFlowUseCase(),
        isReorderBottomSheetVisible,
        fetchPlaylistViewModeFlowUseCase(),
        fetchSecretModeEnabledFlowUseCase(),
    ) { playlistList, downloadTarget, isReorderVisible, viewMode, isSecretModeEnabled ->
        PlaylistUiState(
            playlists = playlistList
                .filterNot { it.type.isSecret }
                .map { it.toUiModel(isDownloadTarget = it.id == downloadTarget.targetId) },
            isReorderBottomSheetVisible = isReorderVisible,
            viewMode = viewMode,
            secretPlaylistNames = playlistList.filter { it.type.isSecret }.map { it.name }.takeIf { isSecretModeEnabled },
        )
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlaylistUiState())

    private val intents = Channel<PlaylistIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: PlaylistIntent) { intents.trySend(intent) }

    private fun handleIntent(intent: PlaylistIntent) {
        when (intent) {
            is PlaylistIntent.OnClickPlaylistItem -> navigateToPlaylistDetailScreen(intent.playlistInfo)
            is PlaylistIntent.MakeNewPlaylist -> makeNewPlaylist(intent.title, intent.type)
            is PlaylistIntent.OnClickDeletePlaylist -> deletePlaylist(intent.data.id)
            // 비밀 플레이리스트는 이 목록에 없어 곡까지 지우는 선택지가 뜨지 않는다.
            is PlaylistIntent.OnClickDeletePlaylistWithTracks -> Unit
            is PlaylistIntent.OnClickModifyPlaylist -> navigateToPlaylistEditScreen(intent.data)
            is PlaylistIntent.OnClickAddPlaylist -> navigateToAddPlaylistScreen(intent.data)
            is PlaylistIntent.OnClickShowReorderBottomSheet -> isReorderBottomSheetVisible.value = true
            is PlaylistIntent.OnDismissReorderBottomSheet -> isReorderBottomSheetVisible.value = false
            is PlaylistIntent.OnReorderPlaylist -> reorderPlaylist(intent.orderedIds)
            is PlaylistIntent.OnClickListeningMode -> enterListeningMode(intent.data, confirmed = false)
            is PlaylistIntent.OnConfirmListeningMode -> enterListeningMode(intent.data, confirmed = true)
            is PlaylistIntent.OnSelectViewMode -> selectViewMode(intent.viewMode)
        }
    }

    private fun selectViewMode(viewMode: PlaylistViewMode) {
        viewModelScope.launch {
            updatePlaylistViewModeUseCase(viewMode).onFailure {
                eventChannel.send(PlaylistEvent.ShowToast(PlaylistEvent.VIEW_MODE_FAILED_MESSAGE))
            }
        }
    }

    private fun enterListeningMode(data: PlaylistItemUiState, confirmed: Boolean) {
        viewModelScope.launch {
            val event = when (listeningModeEntry.enter(data.id, confirmed)) {
                ListeningModeEntryResult.ENTER -> PlaylistEvent.NavigateToListeningModeScreen
                ListeningModeEntryResult.ASK -> PlaylistEvent.ConfirmListeningMode(data)
                ListeningModeEntryResult.FAILED -> PlaylistEvent.ShowToast(ListeningModeEntry.PLAY_FAILED_MESSAGE)
            }
            eventChannel.send(event)
        }
    }

    private fun reorderPlaylist(orderedIds: List<Int>) {
        viewModelScope.launch {
            updatePlaylistSequenceUseCase(orderedIds).onFailure {
                // 쓰기가 실패하면 DB 가 그대로라 Flow 가 재방출되지 않는다. 말해 주지 않으면
                // 시트는 새 순서를, 격자는 옛 순서를 동시에 보여준다.
                eventChannel.send(PlaylistEvent.ShowToast(PlaylistEvent.REORDER_FAILED_MESSAGE))
            }
        }
    }

    private fun navigateToPlaylistDetailScreen(playlistInfo: PlaylistItemUiState) {
        viewModelScope.launch {
            eventChannel.send(PlaylistEvent.NavigateToPlaylistDetailScreen(playlistInfo))
        }
    }

    private fun navigateToPlaylistEditScreen(playlistInfo: PlaylistItemUiState) {
        viewModelScope.launch {
            eventChannel.send(PlaylistEvent.NavigateToPlaylistEditScreen(playlistInfo.id))
        }
    }

    private fun navigateToAddPlaylistScreen(data: PlaylistItemUiState) {
        viewModelScope.launch {
            eventChannel.send(PlaylistEvent.NavigateToPlaylistAddScreen(data.id, data.name))
        }
    }

    private fun makeNewPlaylist(title: String, type: PlaylistType) {
        viewModelScope.launch {
            addNewPlaylistUseCase(title, type)
                .onSuccess {
                    // 이 목록에는 비밀 플레이리스트가 나오지 않는다. 알리지 않으면 만들어지지 않은 것과 구별되지 않는다.
                    if (type.isSecret) eventChannel.send(PlaylistEvent.ShowToast(PlaylistEvent.SECRET_MADE_MESSAGE))
                }
                .onFailure { eventChannel.send(PlaylistEvent.ShowToast(PlaylistEvent.MAKE_FAILED_MESSAGE)) }
        }
    }

    private fun deletePlaylist(playlistId: Int) {
        viewModelScope.launch {
            deletePlaylistUseCase(playlistId).onFailure {
                eventChannel.send(PlaylistEvent.ShowToast(PlaylistEvent.DELETE_FAILED_MESSAGE))
            }
        }
    }
}
