package com.kintmin.presentation.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalWindowInfo

/** 창이 가로로 긴가. 기기 방향이 아니라 창 크기로 판단해야 분할 화면에서도 맞다. */
@Composable
fun isLandscapeWindow(): Boolean =
    LocalWindowInfo.current.containerSize.let { it.width > it.height }
