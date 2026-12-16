package com.kintmin.presentation.ui.listening_mode

import com.kintmin.presentation.platform.device.BatteryState

/** Android 가 배터리 부족을 처음 알리는 수준이다. */
internal const val KEEP_AWAKE_MIN_BATTERY = 15

/** 재생 중에만 켜 두고, 충전 중이 아니면서 배터리가 낮으면 OS 를 따른다. 읽을 수 없는 배터리는 막지 않는다. */
internal fun shouldKeepListeningModeAwake(isPlaying: Boolean, battery: BatteryState): Boolean =
    isPlaying && (battery.isCharging || (battery.level ?: 100) >= KEEP_AWAKE_MIN_BATTERY)
