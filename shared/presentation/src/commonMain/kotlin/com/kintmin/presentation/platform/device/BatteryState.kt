package com.kintmin.presentation.platform.device

import androidx.compose.runtime.Composable

/** [level] 은 0~100. 읽을 수 없으면 null 이다. */
data class BatteryState(
    val level: Int?,
    val isCharging: Boolean,
)

/** 화면에 있는 동안 배터리 상태를 따라간다. */
@Composable
expect fun rememberBatteryState(): BatteryState
