package com.kintmin.domain.device_transfer.usecase

import com.kintmin.domain.device_transfer.model.DataMigrationSendStatus
import com.kintmin.domain.device_transfer.repository.MigrationSendServerRepository
import kotlinx.coroutines.flow.StateFlow

class FetchMigrationSendStatusUseCase(
    private val repository: MigrationSendServerRepository,
) {
    operator fun invoke(): StateFlow<DataMigrationSendStatus> = repository.status
}
