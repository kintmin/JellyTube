package com.kintmin.data.device.model

data class AppEnvironmentDto(
    val appVersion: String,
    val osVersion: String,
    val deviceModel: String,
    val lastExitReason: String?,
)
