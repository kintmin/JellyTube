package com.kintmin.data.device

import com.kintmin.data.device.model.AppEnvironmentDto
import com.kintmin.data.device.model.ConnectionStatusDto
import com.kintmin.data.device.model.DeviceMemoryDto
import com.kintmin.data.device.model.ExternalDisplayDto

interface DeviceStatus {

    fun getSystemMemory(): Result<DeviceMemoryDto>
    fun getConnectionStatus(): Result<ConnectionStatusDto>
    fun getAppEnvironment(): Result<AppEnvironmentDto>
    fun getBootId(): Result<String?>
    fun getExternalDisplays(): Result<List<ExternalDisplayDto>>
}