package com.kintmin.presentation.designsystem.component.list

import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object JellyTubeListItemDefaults {
    /** 행 아이콘과 보조 글자의 기본색은 흐린 onSurfaceVariant 라 본문 밝기로 맞춘다. */
    @Composable
    fun colors(): ListItemColors {
        val content = MaterialTheme.colorScheme.onSurface
        return ListItemDefaults.colors(
            containerColor = Color.Transparent,
            leadingIconColor = content,
            trailingIconColor = content,
            supportingColor = content,
        )
    }
}
