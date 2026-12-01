package com.kintmin.presentation.platform

import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.runtime.Composable

@Composable
actual fun ReportFullyDrawnEffect(isDrawn: Boolean) {
    ReportDrawnWhen { isDrawn }
}
