package com.kintmin.presentation.ui.main.playlist

import com.kintmin.domain.app_setting.model.PlaylistViewMode

data class PlaylistUiState(
    val playlists: List<PlaylistItemUiState> = emptyList(),
    val isReorderBottomSheetVisible: Boolean = false,
    val viewMode: PlaylistViewMode = PlaylistViewMode.DEFAULT,
)
