package com.kintmin.presentation.ui.setting.file_share_receive

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.audio_track.usecase.UpdatePlaylistIdOnDownloadUseCase
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.domain.playlist.usecase.AddNewPlaylistUseCase
import com.kintmin.domain.playlist.usecase.FetchDownloadTargetPlaylistsFlowUseCase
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

class SettingFileShareReceiveViewModel constructor(
    fetchDownloadTargetPlaylistsFlowUseCase: FetchDownloadTargetPlaylistsFlowUseCase,
    private val fileShareServerController: FileShareServerController,
    private val updatePlaylistIdOnDownloadUseCase: UpdatePlaylistIdOnDownloadUseCase,
    private val addNewPlaylistUseCase: AddNewPlaylistUseCase,
) : ViewModel() {

    private val isPlaylistBottomSheetVisible = MutableStateFlow(false)
    private val eventChannel = Channel<SettingFileShareReceiveEvent>(Channel.BUFFERED)
    val eventFlow: Flow<SettingFileShareReceiveEvent> = eventChannel.receiveAsFlow()

    val uiState: StateFlow<SettingFileShareReceiveUiState> = combine(
        fileShareServerController.isRunning,
        fetchDownloadTargetPlaylistsFlowUseCase(),
        isPlaylistBottomSheetVisible,
    ) { isRunning, downloadTarget, isSheetVisible ->
        val selectablePlaylistList = downloadTarget.selectable.map { playlist ->
            DownloadPlaylistUiState(
                id = playlist.id,
                name = if (playlist.type == PlaylistType.UNCATEGORIZED) PlaylistType.UNCATEGORIZED.defaultName else playlist.name,
                isSelected = playlist.id == downloadTarget.targetId,
                isSecret = playlist.type.isSecret,
            )
        }
        SettingFileShareReceiveUiState(
            serverStatus = if (isRunning) ServerStatus.RUNNING else ServerStatus.STOPPED,
            playlistIdOnDownloadName = selectablePlaylistList.firstOrNull { it.isSelected }?.name
                ?: PlaylistType.UNCATEGORIZED.defaultName,
            selectablePlaylistList = selectablePlaylistList,
            isPlaylistBottomSheetVisible = isSheetVisible,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        SettingFileShareReceiveUiState(),
    )

    private val intents = Channel<SettingFileShareReceiveIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: SettingFileShareReceiveIntent) { intents.trySend(intent) }

    private fun handleIntent(intent: SettingFileShareReceiveIntent) {
        when (intent) {
            SettingFileShareReceiveIntent.OnClickStartServer -> startServer()
            SettingFileShareReceiveIntent.OnClickStopServer -> fileShareServerController.stop()
            SettingFileShareReceiveIntent.OnClickPlaylistIdOnDownload -> isPlaylistBottomSheetVisible.value = true
            SettingFileShareReceiveIntent.OnDismissPlaylistBottomSheet -> isPlaylistBottomSheetVisible.value = false
            is SettingFileShareReceiveIntent.OnSelectPlaylistIdOnDownload -> updatePlaylistIdOnDownload(intent.playlistId)
            is SettingFileShareReceiveIntent.OnCreatePlaylistIdOnDownload -> createPlaylist(intent.title)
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

    private fun createPlaylist(title: String) {
        viewModelScope.launch {
            addNewPlaylistUseCase(title)
                .onSuccess(::updatePlaylistIdOnDownload)
                .onFailure {
                    isPlaylistBottomSheetVisible.value = false
                    eventChannel.send(
                        SettingFileShareReceiveEvent.ShowToast("플레이리스트를 만들지 못했습니다. 저장 공간을 확인하고 다시 시도해 주세요."),
                    )
                }
        }
    }
}
