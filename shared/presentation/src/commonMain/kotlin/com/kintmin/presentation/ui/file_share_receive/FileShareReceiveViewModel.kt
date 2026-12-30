package com.kintmin.presentation.ui.file_share_receive

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.audio_track.usecase.UpdatePlaylistIdOnDownloadUseCase
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.domain.playlist.usecase.AddNewPlaylistUseCase
import com.kintmin.domain.playlist.usecase.FetchDownloadTargetPlaylistsFlowUseCase
import com.kintmin.domain.secret_mode.usecase.FetchSecretModeEnabledFlowUseCase
import com.kintmin.presentation.component.bottom_sheet.DownloadPlaylistUiState
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.port.local_network.FileShareServerController
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FileShareReceiveViewModel constructor(
    fetchDownloadTargetPlaylistsFlowUseCase: FetchDownloadTargetPlaylistsFlowUseCase,
    fetchSecretModeEnabledFlowUseCase: FetchSecretModeEnabledFlowUseCase,
    private val fileShareServerController: FileShareServerController,
    private val updatePlaylistIdOnDownloadUseCase: UpdatePlaylistIdOnDownloadUseCase,
    private val addNewPlaylistUseCase: AddNewPlaylistUseCase,
) : ViewModel() {

    private val isPlaylistBottomSheetVisible = MutableStateFlow(false)
    private val eventChannel = Channel<FileShareReceiveEvent>(Channel.BUFFERED)
    val eventFlow: Flow<FileShareReceiveEvent> = eventChannel.receiveAsFlow()

    val uiState: StateFlow<FileShareReceiveUiState> = combine(
        fileShareServerController.isRunning,
        fetchDownloadTargetPlaylistsFlowUseCase(),
        isPlaylistBottomSheetVisible,
        fetchSecretModeEnabledFlowUseCase(),
    ) { isRunning, downloadTarget, isSheetVisible, isSecretModeEnabled ->
        val selectablePlaylistList = downloadTarget.selectable.map { playlist ->
            DownloadPlaylistUiState(
                id = playlist.id,
                name = if (playlist.type == PlaylistType.UNCATEGORIZED) PlaylistType.UNCATEGORIZED.defaultName else playlist.name,
                isSelected = playlist.id == downloadTarget.targetId,
                isSecret = playlist.type.isSecret,
                isUncategorized = playlist.type == PlaylistType.UNCATEGORIZED,
            )
        }
        FileShareReceiveUiState(
            serverStatus = if (isRunning) ServerStatus.RUNNING else ServerStatus.STOPPED,
            playlistIdOnDownloadName = selectablePlaylistList.firstOrNull { it.isSelected }?.name
                ?: PlaylistType.UNCATEGORIZED.defaultName,
            selectablePlaylistList = selectablePlaylistList,
            isPlaylistBottomSheetVisible = isSheetVisible,
            isSecretModeEnabled = isSecretModeEnabled,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        FileShareReceiveUiState(),
    )

    private val intents = Channel<FileShareReceiveIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: FileShareReceiveIntent) { intents.trySend(intent) }

    private fun handleIntent(intent: FileShareReceiveIntent) {
        when (intent) {
            FileShareReceiveIntent.OnClickStartServer -> startServer()
            FileShareReceiveIntent.OnClickStopServer -> fileShareServerController.stop()
            FileShareReceiveIntent.OnClickPlaylistIdOnDownload -> isPlaylistBottomSheetVisible.value = true
            FileShareReceiveIntent.OnDismissPlaylistBottomSheet -> isPlaylistBottomSheetVisible.value = false
            is FileShareReceiveIntent.OnSelectPlaylistIdOnDownload -> updatePlaylistIdOnDownload(intent.playlistId)
            is FileShareReceiveIntent.OnCreatePlaylistIdOnDownload -> createPlaylist(intent.title, intent.type)
        }
    }

    /**
     * 화면의 [ServerStatus] 는 서버 상태를 **수집해** 옮긴 것이라 한 디스패치 늦는다. 연타의
     * 두 번째가 그 사이에 들어오므로 서버 상태를 직접 본다.
     */
    private fun startServer() {
        if (fileShareServerController.isRunning.value) return

        fileShareServerController.start()
    }

    private fun updatePlaylistIdOnDownload(playlistId: Int) {
        viewModelScope.launch {
            updatePlaylistIdOnDownloadUseCase(playlistId)
            isPlaylistBottomSheetVisible.value = false
        }
    }

    private fun createPlaylist(title: String, type: PlaylistType) {
        viewModelScope.launch {
            addNewPlaylistUseCase(title, type)
                .onSuccess(::updatePlaylistIdOnDownload)
                .onFailure {
                    isPlaylistBottomSheetVisible.value = false
                    eventChannel.send(
                        FileShareReceiveEvent.ShowToast("플레이리스트를 만들지 못했습니다. 저장 공간을 확인하고 다시 시도해 주세요."),
                    )
                }
        }
    }
}
