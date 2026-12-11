package com.kintmin.domain.device.repository

import com.kintmin.domain.device.model.AppEnvironment
import com.kintmin.domain.device.model.ConnectionStatus
import com.kintmin.domain.device.model.DeviceMemory
import com.kintmin.domain.device.model.ExternalDisplay

interface DeviceStatusRepository {

    fun getSystemMemory(): Result<DeviceMemory>
    fun getConnectionStatus(): Result<ConnectionStatus>
    fun getAppEnvironment(): Result<AppEnvironment>

    /** 기기가 다시 켜질 때마다 바뀐다. 같은 부팅 안에서는 앱을 다시 띄워도 같다. null 이면 이 플랫폼은 가를 수 없다. */
    fun getBootId(): Result<String?>
    fun getExternalDisplays(): Result<List<ExternalDisplay>>
}