package com.kintmin.domain.data_migration.repository

import com.kintmin.domain.data_migration.MigrationSendHandler
import com.kintmin.domain.data_migration.model.DataMigrationSendStatus
import kotlinx.coroutines.flow.StateFlow

interface MigrationSendServerRepository {
    val status: StateFlow<DataMigrationSendStatus>

    fun open(handler: MigrationSendHandler)

    fun close()
}
