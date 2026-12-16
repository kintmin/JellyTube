package com.kintmin.data.device.model

data class DeviceMemoryDto(
    val availableRemMemory: Long,
    val isLowRemMemory: Boolean,
    val availableStorage: Long,
)