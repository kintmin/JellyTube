package com.kintmin.presentation.ui.file_share_receive

import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.presentation.mvi.ThrottledIntent

sealed interface FileShareReceiveIntent {
    data object OnClickStartServer : FileShareReceiveIntent
    data object OnClickStopServer : FileShareReceiveIntent
    data object OnClickPlaylistIdOnDownload : FileShareReceiveIntent
    data object OnDismissPlaylistBottomSheet : FileShareReceiveIntent
    data class OnSelectPlaylistIdOnDownload(val playlistId: Int) : FileShareReceiveIntent
    data class OnCreatePlaylistIdOnDownload(val title: String, val type: PlaylistType) : FileShareReceiveIntent, ThrottledIntent
}
