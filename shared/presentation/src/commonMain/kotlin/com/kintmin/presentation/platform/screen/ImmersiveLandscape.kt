package com.kintmin.presentation.platform.screen

import androidx.compose.runtime.Composable

/**
 * 이 화면에 있는 동안 가로로 고정하고 시스템 바를 숨긴다. 떠나면 원래대로 돌린다.
 * OS 가 방향 고정을 허락하지 않는 화면에서는 바만 숨긴다.
 */
@Composable
expect fun ImmersiveLandscapeEffect()
