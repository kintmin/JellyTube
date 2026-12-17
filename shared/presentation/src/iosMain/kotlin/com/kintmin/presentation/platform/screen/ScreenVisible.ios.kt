package com.kintmin.presentation.platform.screen

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.LifecycleResumeEffect

// 앱 전환기에서 쓸어 종료하면 멈춤까지만 오고 백그라운드 전환은 오지 않는다.
@Composable
actual fun ScreenVisibleEffect(onVisible: () -> Unit, onHidden: () -> Unit) {
    LifecycleResumeEffect(Unit) {
        onVisible()
        onPauseOrDispose { onHidden() }
    }
}
