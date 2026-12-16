package com.kintmin.presentation.designsystem.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** 진행 표시와 슬라이더의 기본색 primary 는 어두운 면 위에서 대비가 2.6:1 이라 tertiary 로 덮는다. */
object JellyTubeProgressIndicatorDefaults {
    val color: Color @Composable get() = MaterialTheme.colorScheme.tertiary
}

object JellyTubeSliderDefaults {
    @Composable
    fun colors(): SliderColors = SliderDefaults.colors(
        thumbColor = MaterialTheme.colorScheme.tertiary,
        activeTrackColor = MaterialTheme.colorScheme.tertiary,
        activeTickColor = MaterialTheme.colorScheme.onTertiary,
    )
}
