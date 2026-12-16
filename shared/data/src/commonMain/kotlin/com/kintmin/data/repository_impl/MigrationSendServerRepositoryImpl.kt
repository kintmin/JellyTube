package com.kintmin.data.repository_impl

import com.kintmin.data.file_share.server.SharedFileShareServer
import com.kintmin.domain.device_transfer.model.DataMigrationSendStatus
import com.kintmin.domain.device_transfer.port.MigrationSendHandler
import com.kintmin.domain.device_transfer.repository.MigrationSendServerRepository
import kotlinx.coroutines.flow.StateFlow

internal class MigrationSendServerRepositoryImpl(
    private val server: SharedFileShareServer,
) : MigrationSendServerRepository {

    override val status: StateFlow<DataMigrationSendStatus> = server.migrationSendStatus

    /** 이미 열려 있으면 새 코드로 다시 연다. */
    override fun open(handler: MigrationSendHandler) = server.openMigrationSend(handler)

    override fun close() = server.closeMigrationSend()
}
