package com.kintmin.presentation.ui.main.playlist

import com.kintmin.domain.app_setting.model.PlaylistViewMode

val PlaylistViewMode.columnCount: Int
    get() = when (this) {
        PlaylistViewMode.LIST -> 1
        PlaylistViewMode.GRID -> 2
        PlaylistViewMode.COMPACT_GRID -> 3
    }
