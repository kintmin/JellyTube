package com.kintmin.presentation.ui.playlist_edit.list

import com.kintmin.presentation.mvi.ThrottledIntent


sealed interface PlaylistEditListIntent {
    data class OnClickEditCheck(val data: PlaylistEditListItemUiState) : PlaylistEditListIntent
    data class ReorderAudioItem(
        val reorderData: PlaylistEditListItemUiState,
        val targetData: PlaylistEditListItemUiState,
    ) : PlaylistEditListIntent

    data class OnDragSelectItems(val checkedIds: Set<Int>) : PlaylistEditListIntent
    data object OnClickClearCheckedItemList: PlaylistEditListIntent
    data object OnClickFullDeleteAudioMediaList : PlaylistEditListIntent, ThrottledIntent
    data object OnClickDeleteAudioMediaListInPlaylist : PlaylistEditListIntent, ThrottledIntent
    data class OnEditPlaylistTitle(val title: String) : PlaylistEditListIntent
    data class OnEditPlaylistDescription(val description: String) : PlaylistEditListIntent
    // ByteArray 는 내용으로 비교되지 않으므로 data class 로 두지 않는다.
    class OnPickPlaylistImage(val imageData: ByteArray) : PlaylistEditListIntent, ThrottledIntent
    data object OnClickResetPlaylistImage : PlaylistEditListIntent, ThrottledIntent
}