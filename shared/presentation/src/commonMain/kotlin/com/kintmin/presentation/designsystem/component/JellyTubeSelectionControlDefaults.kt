package com.kintmin.presentation.designsystem.component

import androidx.compose.material3.CheckboxColors
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButtonColors
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme

/** 고르지 않은 테두리의 기본색은 흐린 onSurfaceVariant 라 본문 밝기로, 라디오의 고른 점은 primary 가 어두운 면 위에서 대비가 모자라 tertiary 로 맞춘다. */
object JellyTubeSelectionControlDefaults {
    @Composable
    fun checkboxColors(): CheckboxColors = CheckboxDefaults.colors(uncheckedColor = MaterialTheme.colorScheme.onSurface)

    @Composable
    fun radioButtonColors(): RadioButtonColors =
        RadioButtonDefaults.colors(
            selectedColor = MaterialTheme.colorScheme.tertiary,
            unselectedColor = MaterialTheme.colorScheme.onSurface,
        )

    @Composable
    fun switchColors(): SwitchColors =
        SwitchDefaults.colors(
            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
            checkedTrackColor = switchCheckedTrack,
            checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = JellyTubeTheme.colors.contentMuted,
            uncheckedTrackColor = JellyTubeTheme.colors.emptyTrack,
            uncheckedBorderColor = Color.Transparent,
        )
}
