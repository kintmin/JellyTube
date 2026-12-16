package com.kintmin.presentation.platform.screen

import androidx.compose.runtime.Composable

/** iOS 에는 다 그렸다고 알릴 곳이 없다. 성능 측정이 Android 기기에서만 돈다. */
@Composable
actual fun ReportFullyDrawnEffect(isDrawn: Boolean) = Unit
