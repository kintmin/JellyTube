package com.kintmin.presentation.platform

import androidx.compose.runtime.Composable

/** 창이 가로로 긴가. 기기 방향이 아니라 창 크기로 판단해야 분할 화면에서도 맞다. */
@Composable
expect fun isLandscapeWindow(): Boolean
