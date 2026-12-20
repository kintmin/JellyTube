package com.kintmin.domain.device.model

data class AppEnvironment(
    val appVersion: String,
    val osVersion: String,
    val deviceModel: String,
    val lastExitReason: String?,
)
