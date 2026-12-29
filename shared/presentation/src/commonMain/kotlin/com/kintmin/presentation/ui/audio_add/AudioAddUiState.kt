package com.kintmin.presentation.ui.audio_add

import com.kintmin.presentation.component.bottom_sheet.DownloadPlaylistUiState

data class AudioAddUiState(
    val selectablePlaylistList: List<DownloadPlaylistUiState> = emptyList(),
    val isSecretModeEnabled: Boolean = false,
    val isImportPlaylistBottomSheetVisible: Boolean = false,
    val isPhoneTransferBottomSheetVisible: Boolean = false,
    val isImportBottomSheetVisible: Boolean = false,
    val deviceFolderList: List<DeviceFolderUiState> = emptyList(),
    val importProgress: ImportProgress? = null,
    /** null 은 아직 불러오는 중이다. 빈 목록과 가르지 않으면 첫 프레임에 빈 화면이 깜빡인다. */
    val recentlyAddedList: List<RecentAudioMediaUiState>? = null,
    val recentlyLyricsEditedList: List<RecentAudioMediaUiState> = emptyList(),
    val recentlyAudioEditedList: List<RecentAudioMediaUiState> = emptyList(),
    val recentlyThumbnailEditedList: List<RecentAudioMediaUiState> = emptyList(),
)

data class DeviceFolderUiState(
    val path: String,
    val audioCount: Int,
) {
    val name: String get() = path.substringAfterLast('/').ifEmpty { path }
}

data class ImportProgress(
    val doneCount: Int,
    val totalCount: Int,
    val isCancelRequested: Boolean = false,
)

data class RecentAudioMediaUiState(
    val id: Int,
    val name: String,
    val imageFileFullPath: String?,
    val description: String,
)
