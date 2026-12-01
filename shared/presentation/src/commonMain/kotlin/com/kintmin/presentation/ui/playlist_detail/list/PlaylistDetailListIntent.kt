package com.kintmin.presentation.ui.playlist_detail.list

import com.kintmin.presentation.mvi.QueueThrottledIntent
import com.kintmin.presentation.mvi.ThrottledIntent


sealed interface PlaylistDetailListIntent {
    data class OnClickAudioItem(val data: PlaylistDetailListItemUiState) : PlaylistDetailListIntent, QueueThrottledIntent
    data class OnClickShowDetailAudioMedia(val data: PlaylistDetailListItemUiState) : PlaylistDetailListIntent, ThrottledIntent
    data class OnClickEditPlaylist(val data: PlaylistDetailListItemUiState) : PlaylistDetailListIntent, ThrottledIntent
    data class OnReorderAudioMedia(
        val reorderData: PlaylistDetailListItemUiState,
        val targetData: PlaylistDetailListItemUiState,
    ) : PlaylistDetailListIntent
    data class OnClickEditAudioMedia(val data: PlaylistDetailListItemUiState) : PlaylistDetailListIntent, ThrottledIntent
    data class OnClickRemoveFromPlaylist(val data: PlaylistDetailListItemUiState) : PlaylistDetailListIntent, ThrottledIntent

    /** 음원 파일까지 지운다. 모든 플레이리스트에서 사라진다. */
    data class OnClickDeleteAudioMedia(val data: PlaylistDetailListItemUiState) : PlaylistDetailListIntent, ThrottledIntent
    data class OnChangeSearchText(val searchText: String) : PlaylistDetailListIntent
}
