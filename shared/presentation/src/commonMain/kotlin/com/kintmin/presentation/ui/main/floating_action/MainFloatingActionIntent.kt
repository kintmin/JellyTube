package com.kintmin.presentation.ui.main.floating_action

import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.presentation.mvi.ThrottledIntent

sealed interface MainFloatingActionIntent {
    data class OnClickDownload(val url: String, val playlistId: Int) : MainFloatingActionIntent, ThrottledIntent
    data object OnClickPlaylistButton : MainFloatingActionIntent
    data object OnDismissPlaylistBottomSheet : MainFloatingActionIntent
    data class OnSelectPlaylist(val playlistId: Int) : MainFloatingActionIntent
    data class OnCreatePlaylist(val title: String, val type: PlaylistType) : MainFloatingActionIntent, ThrottledIntent

    /** 재생목록에서 연 영상을 받을 때 그 곡만 받을지 재생목록 전체를 받을지 고른다. */
    data object OnChooseSingleDownload : MainFloatingActionIntent
    data object OnChoosePlaylistDownload : MainFloatingActionIntent
    data object OnDismissDownloadChoice : MainFloatingActionIntent

    data class OnChangeUrl(val url: String) : MainFloatingActionIntent
}
