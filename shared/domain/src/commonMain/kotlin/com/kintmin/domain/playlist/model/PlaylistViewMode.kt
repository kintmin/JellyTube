package com.kintmin.domain.playlist.model

enum class PlaylistViewMode {
    LIST,
    GRID,
    COMPACT_GRID;

    companion object {
        val DEFAULT = GRID
    }
}
