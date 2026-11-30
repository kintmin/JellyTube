package com.kintmin.domain.app_setting.model

enum class PlaylistViewMode {
    LIST,
    GRID,
    COMPACT_GRID;

    companion object {
        val DEFAULT = GRID
    }
}
