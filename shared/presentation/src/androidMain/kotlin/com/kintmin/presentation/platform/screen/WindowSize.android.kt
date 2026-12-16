package com.kintmin.presentation.platform.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.IntSize
import androidx.window.layout.WindowMetricsCalculator

// LocalWindowInfo 의 창 크기를 값으로 쓰지 않는다. 회전에 액티비티를 다시 만들지 않으면 그 값이 한 번 늦게
// 바뀌는 기기가 있다(Android 9). 구성의 화면 크기도 쓰지 않는다. Android 14 까지는 시스템 바를 뺀 값이다.
@Composable
actual fun windowSize(): IntSize {
    val context = LocalContext.current
    // 둘 다 다시 재는 신호로만 쓴다. 구성만 보면 Android 12L·13 에서 크기만 바뀔 때 늦는다.
    return remember(LocalConfiguration.current, LocalWindowInfo.current.containerSize) {
        val bounds = WindowMetricsCalculator.getOrCreate().computeCurrentWindowMetrics(context).bounds
        IntSize(bounds.width(), bounds.height())
    }
}
