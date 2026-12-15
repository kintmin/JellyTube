package com.kintmin.presentation.platform.screen

import androidx.compose.runtime.Composable

/** 이 화면이 사용자에게 보이기 시작하면 [onVisible], 더는 보이지 않거나 떠나면 [onHidden] 을 부른다. */
@Composable
expect fun ScreenVisibleEffect(onVisible: () -> Unit, onHidden: () -> Unit)
