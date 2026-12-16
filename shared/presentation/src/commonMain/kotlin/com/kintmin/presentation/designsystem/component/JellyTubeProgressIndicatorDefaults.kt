package com.kintmin.presentation.designsystem.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** 기본색 primary 는 어두운 면 위에서 대비가 2.6:1 이라 tertiary 로 덮는다. */
object JellyTubeProgressIndicatorDefaults {
    val color: Color @Composable get() = MaterialTheme.colorScheme.tertiary
}
