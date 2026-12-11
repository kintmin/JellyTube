package com.kintmin.presentation.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration

// LocalWindowInfo 의 창 크기는 쓰지 않는다. 회전에 액티비티를 다시 만들지 않으면 Android 9 에서 그 값이
// 한 번 늦게 바뀌어, 세로에 가로 배치가 나온다.
@Composable
actual fun isLandscapeWindow(): Boolean =
    LocalConfiguration.current.let { it.screenWidthDp > it.screenHeightDp }
