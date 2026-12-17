package com.kintmin.presentation.ui.playlist_detail.list

sealed interface PlaylistDetailListEvent {
    data class NavigateToAudioDetailScreen(val audioMediaId: Int): PlaylistDetailListEvent
    data class NavigateToAudioEditScreen(val audioMediaId: Int): PlaylistDetailListEvent
    data class NavigateToPlaylistEditScreen(val focusAudioMediaId: Int): PlaylistDetailListEvent
    data class ShowToast(val message: String): PlaylistDetailListEvent
    data class ShowAudioUnavailable(val audioMediaId: Int, val mediaName: String): PlaylistDetailListEvent
}
