package com.kintmin.presentation.platform

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

@Composable
actual fun ImmersiveLandscapeEffect() {
    val activity = LocalContext.current.findActivity() ?: return
    // 회전 말고 다른 설정이 바뀌면 액티비티가 다시 만들어진다. 새 인스턴스의 지금 방향은 이미 가로라 처음 값을 넘겨 보존한다.
    val previousOrientation = rememberSaveable { activity.requestedOrientation }
    DisposableEffect(activity) {
        // targetSdk 36 에서는 최소 너비 600dp 이상 화면이 이 요청을 무시한다. 그 화면은 세로로도 그려진다.
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        val insets = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
        val previousBehavior = insets.systemBarsBehavior
        insets.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insets.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            insets.show(WindowInsetsCompat.Type.systemBars())
            insets.systemBarsBehavior = previousBehavior
            // 다시 만들어지는 중에 되돌리면 새 인스턴스가 또 회전해 끝없이 다시 만들어진다.
            if (!activity.isChangingConfigurations) activity.requestedOrientation = previousOrientation
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
