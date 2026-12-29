package com.kintmin.presentation.ui.file_share_receive

import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.presentation.component.bottom_sheet.DownloadPlaylistUiState

data class FileShareReceiveUiState(
    val serverStatus: ServerStatus = ServerStatus.STOPPED,
    val playlistIdOnDownloadName: String = PlaylistType.UNCATEGORIZED.defaultName,
    val selectablePlaylistList: List<DownloadPlaylistUiState> = emptyList(),
    val isPlaylistBottomSheetVisible: Boolean = false,
    val isSecretModeEnabled: Boolean = false,
)

enum class ServerStatus {
    STOPPED,
    RUNNING,
}
