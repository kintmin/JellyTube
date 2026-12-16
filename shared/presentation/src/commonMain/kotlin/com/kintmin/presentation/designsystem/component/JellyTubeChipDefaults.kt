package com.kintmin.presentation.designsystem.component

import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableChipColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object JellyTubeChipDefaults {
    /** 고르지 않은 칩의 글자 기본색은 흐린 onSurfaceVariant 라 본문 밝기로 맞춘다. */
    @Composable
    fun filterChipColors(containerColor: Color = Color.Transparent): SelectableChipColors =
        FilterChipDefaults.filterChipColors(
            containerColor = containerColor,
            labelColor = MaterialTheme.colorScheme.onSurface,
        )
}
