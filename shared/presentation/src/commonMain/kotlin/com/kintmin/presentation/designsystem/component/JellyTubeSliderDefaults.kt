package com.kintmin.presentation.designsystem.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable

private const val INACTIVE_TRACK_ALPHA = 0.16f

/** 값을 고르는 조작이라 켜짐을 뜻하는 강조색을 쓰지 않고 글자색으로 칠한다. */
object JellyTubeSliderDefaults {
    @Composable
    fun colors(): SliderColors = SliderDefaults.colors(
        thumbColor = MaterialTheme.colorScheme.onSurface,
        activeTrackColor = MaterialTheme.colorScheme.onSurface,
        inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = INACTIVE_TRACK_ALPHA),
    )
}
