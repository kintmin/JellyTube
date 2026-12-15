package com.kintmin.domain.data_migration.repository

import com.kintmin.domain.data_migration.model.DataMigrationSendStatus
import com.kintmin.domain.data_migration.port.MigrationSendHandler
import kotlinx.coroutines.flow.StateFlow

interface MigrationSendServerRepository {
    val status: StateFlow<DataMigrationSendStatus>

    fun open(handler: MigrationSendHandler)

    fun close()
}
