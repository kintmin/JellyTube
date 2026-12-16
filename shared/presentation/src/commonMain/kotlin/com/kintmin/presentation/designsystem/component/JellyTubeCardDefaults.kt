package com.kintmin.presentation.designsystem.component

import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

object JellyTubeCardDefaults {
    /** 채운 카드의 기본 바탕은 surfaceContainerHighest 인데, 이 앱의 카드는 그보다 어두운 면에 놓인다. */
    @Composable
    fun cardColors(): CardColors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceDim)
}
