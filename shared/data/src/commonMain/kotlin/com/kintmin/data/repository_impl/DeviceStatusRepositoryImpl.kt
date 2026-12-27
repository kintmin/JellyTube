package com.kintmin.data.repository_impl

import com.kintmin.data.device.DeviceStatus
import com.kintmin.domain.device.model.AppEnvironment
import com.kintmin.domain.device.model.ConnectionStatus
import com.kintmin.domain.device.model.DeviceMemory
import com.kintmin.domain.device.model.ExternalDisplay
import com.kintmin.domain.device.repository.DeviceStatusRepository

class DeviceStatusRepositoryImpl constructor(
    private val deviceStatus: DeviceStatus,
) : DeviceStatusRepository {

    override fun getSystemMemory(): Result<DeviceMemory> {
        return deviceStatus.getSystemMemory().map {
            DeviceMemory(
                availableRemMemory = it.availableRemMemory,
                isLowRemMemory = it.isLowRemMemory,
                availableStorage = it.availableStorage,
            )
        }
    }

    override fun getConnectionStatus(): Result<ConnectionStatus> {
        return deviceStatus.getConnectionStatus().map {
            ConnectionStatus(
                isConnected = it.isConnected,
                isWifi = it.isWifi,
                isCellular = it.isCellular,
                downstreamKbps = it.downstreamKbps,
                upstreamKbps = it.upstreamKbps,
            )
        }
    }

    override fun getAppEnvironment(): Result<AppEnvironment> {
        return deviceStatus.getAppEnvironment().map {
            AppEnvironment(
                appVersion = it.appVersion,
                osVersion = it.osVersion,
                deviceModel = it.deviceModel,
                lastExitReason = it.lastExitReason,
            )
        }
    }

    override fun getBootId(): Result<String?> = deviceStatus.getBootId()

    override fun getExternalDisplays(): Result<List<ExternalDisplay>> {
        return deviceStatus.getExternalDisplays().map { displays ->
            displays.map { ExternalDisplay(width = it.width, height = it.height) }
        }
    }
}
