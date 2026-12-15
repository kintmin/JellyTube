package com.kintmin.presentation.ui.audio_add

import com.kintmin.presentation.mvi.ThrottledIntent

sealed interface AudioAddIntent {
    data class OnSelectInsertAtTopOnDownload(val value: Boolean) : AudioAddIntent
    data object OnClickPlaylistIdOnDownload : AudioAddIntent
    data object OnDismissPlaylistIdOnDownloadBottomSheet : AudioAddIntent
    data class OnSelectPlaylistIdOnDownload(val playlistId: Int) : AudioAddIntent
    data class OnCreatePlaylistIdOnDownload(val title: String) : AudioAddIntent, ThrottledIntent
    data object OnClickImportAudio : AudioAddIntent, ThrottledIntent
    data class OnAudioFilesSelected(val uriStrings: List<String>) : AudioAddIntent
    data class OnSelectImportPlaylist(val playlistId: Int) : AudioAddIntent
    data class OnCreateImportPlaylist(val title: String) : AudioAddIntent, ThrottledIntent
    data object OnDismissImportPlaylistBottomSheet : AudioAddIntent
    data object OnClickCancelImport : AudioAddIntent
    data object OnClickImportDeviceAudio : AudioAddIntent, ThrottledIntent
    data object OnClickOpenImportSheet : AudioAddIntent, ThrottledIntent
    data object OnClickImportFolder : AudioAddIntent, ThrottledIntent
    data class OnAudioFolderSelected(val folderId: String) : AudioAddIntent
    data object OnDeviceAudioPermissionGranted : AudioAddIntent
    data class OnSelectDeviceFolder(val path: String) : AudioAddIntent
    data object OnDismissImportBottomSheet : AudioAddIntent
    data object OnClickFileShareReceive : AudioAddIntent, ThrottledIntent
    data object OnClickPhoneTransfer : AudioAddIntent
    data object OnDismissPhoneTransferBottomSheet : AudioAddIntent
    data object OnSelectPhoneTransferSend : AudioAddIntent, ThrottledIntent
    data object OnSelectPhoneTransferReceive : AudioAddIntent, ThrottledIntent
    data object OnClickDeviceSave : AudioAddIntent, ThrottledIntent
    data class OnClickRecentlyAdded(val audioMediaId: Int) : AudioAddIntent, ThrottledIntent
    data class OnClickRecentlyLyricsEdited(val audioMediaId: Int) : AudioAddIntent, ThrottledIntent
    data class OnClickRecentlyAudioEdited(val audioMediaId: Int) : AudioAddIntent, ThrottledIntent
}
