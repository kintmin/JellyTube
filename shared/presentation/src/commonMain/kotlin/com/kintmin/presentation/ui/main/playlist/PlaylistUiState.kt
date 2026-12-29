package com.kintmin.presentation.ui.main.playlist

import com.kintmin.domain.playlist.model.PlaylistViewMode

data class PlaylistUiState(
    val playlists: List<PlaylistItemUiState> = emptyList(),
    val isReorderBottomSheetVisible: Boolean = false,
    val viewMode: PlaylistViewMode = PlaylistViewMode.DEFAULT,
    /** 비밀모드가 꺼져 있으면 null. 이 화면의 목록에는 비밀 플레이리스트가 없어 이름만 따로 준다. */
    val secretPlaylistNames: List<String>? = null,
)
