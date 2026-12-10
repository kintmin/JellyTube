package com.kintmin.presentation.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp

/** 이 높이(dp)보다 낮으면 가로 화면용 압축 배치를 쓴다. */
private const val COMPACT_HEIGHT_DP = 480

/**
 * 창 높이가 낮은가. 방향이 아니라 높이로 판단해야 분할 화면에서도 맞다.
 * LocalConfiguration 은 Android 전용이라 창 크기를 직접 재서 dp 로 환산한다.
 */
@Composable
fun isCompactWindowHeight(): Boolean =
    with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() } < COMPACT_HEIGHT_DP.dp
