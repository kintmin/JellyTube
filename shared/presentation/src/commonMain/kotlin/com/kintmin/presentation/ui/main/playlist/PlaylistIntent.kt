package com.kintmin.presentation.ui.main.playlist

import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.domain.playlist.model.PlaylistViewMode
import com.kintmin.presentation.mvi.ThrottledIntent


sealed interface PlaylistIntent {
    data class OnClickPlaylistItem(val playlistInfo: PlaylistItemUiState) : PlaylistIntent, ThrottledIntent
    data class MakeNewPlaylist(val title: String, val type: PlaylistType) : PlaylistIntent, ThrottledIntent
    data class OnClickModifyPlaylist(val data: PlaylistItemUiState) : PlaylistIntent, ThrottledIntent
    data class OnClickDeletePlaylist(val data: PlaylistItemUiState) : PlaylistIntent, ThrottledIntent

    /** 담긴 곡의 파일까지 지운다. 비밀 플레이리스트에서만 고를 수 있다. */
    data class OnClickDeletePlaylistWithTracks(val data: PlaylistItemUiState) : PlaylistIntent, ThrottledIntent
    data class OnClickAddPlaylist(val data: PlaylistItemUiState) : PlaylistIntent, ThrottledIntent
    data class OnClickListeningMode(val data: PlaylistItemUiState) : PlaylistIntent, ThrottledIntent
    data class OnConfirmListeningMode(val data: PlaylistItemUiState) : PlaylistIntent, ThrottledIntent
    data object OnClickShowReorderBottomSheet : PlaylistIntent
    data object OnDismissReorderBottomSheet : PlaylistIntent
    data class OnReorderPlaylist(val orderedIds: List<Int>) : PlaylistIntent
    data class OnSelectViewMode(val viewMode: PlaylistViewMode) : PlaylistIntent
}
