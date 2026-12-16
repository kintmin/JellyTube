package com.kintmin.domain.device_transfer.repository

import com.kintmin.domain.device_transfer.model.DataMigrationSendStatus
import com.kintmin.domain.device_transfer.port.MigrationSendHandler
import kotlinx.coroutines.flow.StateFlow

interface MigrationSendServerRepository {
    val status: StateFlow<DataMigrationSendStatus>

    fun open(handler: MigrationSendHandler)

    fun close()
}
