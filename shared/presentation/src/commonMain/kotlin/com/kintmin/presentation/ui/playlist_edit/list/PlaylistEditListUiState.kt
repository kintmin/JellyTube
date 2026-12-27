package com.kintmin.presentation.ui.playlist_edit.list

import com.kintmin.presentation.ui.playlist_edit.header.PlaylistEditHeaderUiState

data class PlaylistEditListUiState(
    val headerData: PlaylistEditHeaderUiState,
    val audioMediaList: List<PlaylistEditListItemUiState> = emptyList(),
    val checkedItemCount: Int = 0,
    val checkedMelodyProjectCount: Int = 0,
) {
    private val checkedItems get() = audioMediaList.filter { it.isChecked }
    val checkedDeviceCount: Int get() = checkedItems.count { it.isDeviceAudio }
    val checkedRedownloadableCount: Int get() = checkedItems.count { !it.isDeviceAudio && it.canRedownload }
}
