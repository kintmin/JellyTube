package com.kintmin.presentation.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp

/** 창이 가로로 긴가. 기기 방향이 아니라 창 크기로 판단해야 분할 화면에서도 맞다. */
@Composable
fun isLandscapeWindow(): Boolean =
    LocalWindowInfo.current.containerSize.let { it.width > it.height }

/** 가로 화면에서 머리말·표지가 서는 왼쪽 기둥의 폭. 넘는 폭은 오른쪽 단의 내용으로 간다. */
val SideColumnWidth = 240.dp
