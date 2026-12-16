package com.kintmin.domain.device.repository

import com.kintmin.domain.device.model.AppEnvironment
import com.kintmin.domain.device.model.ConnectionStatus
import com.kintmin.domain.device.model.DeviceMemory
import com.kintmin.domain.device.model.ExternalDisplay

interface DeviceStatusRepository {

    fun getSystemMemory(): Result<DeviceMemory>
    fun getConnectionStatus(): Result<ConnectionStatus>
    fun getAppEnvironment(): Result<AppEnvironment>

    fun getBootId(): Result<String?>
    fun getExternalDisplays(): Result<List<ExternalDisplay>>
}