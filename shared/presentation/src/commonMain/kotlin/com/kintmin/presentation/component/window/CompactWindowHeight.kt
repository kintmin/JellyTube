package com.kintmin.presentation.component.window

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.platform.screen.windowSize

/** 이 높이(dp)보다 낮으면 가로 화면용 압축 배치를 쓴다. */
private const val COMPACT_HEIGHT_DP = 480

/** 창 높이가 낮은가. 방향이 아니라 높이로 판단해야 분할 화면에서도 맞다. */
@Composable
fun isCompactWindowHeight(): Boolean =
    with(LocalDensity.current) { windowSize().height.toDp() } < COMPACT_HEIGHT_DP.dp
