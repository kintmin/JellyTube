package com.kintmin.presentation.component.bottom_sheet

data class DownloadPlaylistUiState(
    val id: Int,
    val name: String,
    val isSelected: Boolean,
    val isSecret: Boolean,
    val isUncategorized: Boolean,
)
