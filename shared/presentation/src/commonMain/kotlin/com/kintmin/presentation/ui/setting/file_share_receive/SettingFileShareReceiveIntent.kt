package com.kintmin.presentation.ui.setting.file_share_receive

import com.kintmin.presentation.mvi.ThrottledIntent

sealed interface SettingFileShareReceiveIntent {
    data object OnClickStartServer : SettingFileShareReceiveIntent
    data object OnClickStopServer : SettingFileShareReceiveIntent
    data object OnClickPlaylistIdOnDownload : SettingFileShareReceiveIntent
    data object OnDismissPlaylistBottomSheet : SettingFileShareReceiveIntent
    data class OnSelectPlaylistIdOnDownload(val playlistId: Int) : SettingFileShareReceiveIntent
    data class OnCreatePlaylistIdOnDownload(val title: String) : SettingFileShareReceiveIntent, ThrottledIntent
}
