package com.kintmin.presentation.designsystem.component

import androidx.compose.material3.CheckboxColors
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButtonColors
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.runtime.Composable

/** 고르지 않은 체크박스·라디오의 테두리 기본색은 흐린 onSurfaceVariant 라 본문 밝기로 맞춘다. */
object JellyTubeSelectionControlDefaults {
    @Composable
    fun checkboxColors(): CheckboxColors = CheckboxDefaults.colors(uncheckedColor = MaterialTheme.colorScheme.onSurface)

    @Composable
    fun radioButtonColors(): RadioButtonColors =
        RadioButtonDefaults.colors(unselectedColor = MaterialTheme.colorScheme.onSurface)
}
