package com.kintmin.domain.device_transfer.usecase

import com.kintmin.domain.device_transfer.model.MigrationEndpoint
import com.kintmin.domain.device_transfer.repository.DataMigrationRepository

class PairMigrationSourceUseCase constructor(
    private val dataMigrationRepository: DataMigrationRepository,
) {
    suspend operator fun invoke(endpoint: MigrationEndpoint, code: String): Result<String> =
        dataMigrationRepository.pair(endpoint, code.trim())
}
