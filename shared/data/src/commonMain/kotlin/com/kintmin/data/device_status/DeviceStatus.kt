package com.kintmin.data.device_status

import com.kintmin.data.device_status.model.AppEnvironmentDto
import com.kintmin.data.device_status.model.ConnectionStatusDto
import com.kintmin.data.device_status.model.DeviceMemoryDto
import com.kintmin.data.device_status.model.ExternalDisplayDto

interface DeviceStatus {

    fun getSystemMemory(): Result<DeviceMemoryDto>
    fun getConnectionStatus(): Result<ConnectionStatusDto>
    fun getAppEnvironment(): Result<AppEnvironmentDto>
    fun getBootId(): Result<String?>
    fun getExternalDisplays(): Result<List<ExternalDisplayDto>>
}