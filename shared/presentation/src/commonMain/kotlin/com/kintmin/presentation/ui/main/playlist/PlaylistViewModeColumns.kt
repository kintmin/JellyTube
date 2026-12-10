package com.kintmin.presentation.ui.main.playlist

import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.ui.unit.dp
import com.kintmin.domain.app_setting.model.PlaylistViewMode

val PlaylistViewMode.columnCount: Int
    get() = when (this) {
        PlaylistViewMode.LIST -> 1
        PlaylistViewMode.GRID -> 2
        PlaylistViewMode.COMPACT_GRID -> 3
    }

/** 가로의 오른쪽 단. 카드가 세로 폰의 2·3열(약 180·120dp)보다 많이 작아지지 않게 최소 폭을 두고, 넓은 만큼 열을 늘린다. */
val PlaylistViewMode.sideBySideColumns: GridCells
    get() = when (this) {
        PlaylistViewMode.LIST -> GridCells.Fixed(1)
        PlaylistViewMode.GRID -> GridCells.Adaptive(160.dp)
        PlaylistViewMode.COMPACT_GRID -> GridCells.Adaptive(110.dp)
    }
