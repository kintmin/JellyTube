package com.kintmin.presentation.designsystem.component.top_app_bar

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
object JellyTubeTopAppBarDefaults {
    val height = 56.dp
    val compactHeight = 48.dp

    // IconButton 이 48dp 터치 타깃을 따로 유지하므로 아이콘만 줄어도 누르는 영역은 그대로다.
    val iconSize = 22.dp

    /** 액션 아이콘의 기본색은 흐린 onSurfaceVariant 라 뒤로가기·제목과 같은 밝기로 맞춘다. */
    @Composable
    fun colors(containerColor: Color = MaterialTheme.colorScheme.surface): TopAppBarColors =
        TopAppBarDefaults.topAppBarColors(
            containerColor = containerColor,
            actionIconContentColor = MaterialTheme.colorScheme.onSurface,
        )
}
