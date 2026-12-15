package com.kintmin.domain.device_transfer.usecase

import com.kintmin.domain.device_transfer.repository.MigrationSendServerRepository

class CloseMigrationSendUseCase(
    private val repository: MigrationSendServerRepository,
) {
    operator fun invoke() = repository.close()
}
