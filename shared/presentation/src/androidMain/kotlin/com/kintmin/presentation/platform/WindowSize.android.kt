package com.kintmin.presentation.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.window.layout.WindowMetricsCalculator

// LocalWindowInfo 의 창 크기는 쓰지 않는다. 회전에 액티비티를 다시 만들지 않으면 Android 9 에서 그 값이
// 한 번 늦게 바뀐다. 구성의 화면 크기도 쓰지 않는다. Android 14 까지는 시스템 바를 뺀 값이다.
@Composable
actual fun windowSize(): IntSize {
    // 읽어 두어야 회전·분할 화면에서 다시 잰다.
    LocalConfiguration.current
    val bounds = WindowMetricsCalculator.getOrCreate().computeCurrentWindowMetrics(LocalContext.current).bounds
    return IntSize(bounds.width(), bounds.height())
}
