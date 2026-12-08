package com.kintmin.presentation.ui.audio_add

import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.presentation.ui.common.DownloadPlaylistUiState

data class AudioAddUiState(
    val shouldInsertAtTopOnDownload: Boolean = false,
    val playlistIdOnDownloadName: String = PlaylistType.UNCATEGORIZED.defaultName,
    val selectablePlaylistList: List<DownloadPlaylistUiState> = emptyList(),
    val isPlaylistIdOnDownloadBottomSheetVisible: Boolean = false,
    val isImportPlaylistBottomSheetVisible: Boolean = false,
    val isPhoneTransferBottomSheetVisible: Boolean = false,
    val importProgress: ImportProgress? = null,
    val recentlyAddedList: List<RecentAudioMediaUiState> = emptyList(),
    val recentlyLyricsEditedList: List<RecentAudioMediaUiState> = emptyList(),
    val recentlyAudioEditedList: List<RecentAudioMediaUiState> = emptyList(),
)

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
