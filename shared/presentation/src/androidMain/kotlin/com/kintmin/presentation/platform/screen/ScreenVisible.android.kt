package com.kintmin.presentation.platform.screen

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.LifecycleStartEffect

// 멀티 윈도나 위에 뜬 투명 Activity 는 멈춤만 일으키고 화면은 그대로 보인다.
@Composable
actual fun ScreenVisibleEffect(onVisible: () -> Unit, onHidden: () -> Unit) {
    LifecycleStartEffect(Unit) {
        onVisible()
        onStopOrDispose { onHidden() }
    }
}
