package com.kintmin.domain.device_transfer.usecase

import com.kintmin.domain.device_transfer.model.MigrationFile
import com.kintmin.domain.device_transfer.repository.DataMigrationRepository

class ResolveMigrationFilePathUseCase constructor(
    private val dataMigrationRepository: DataMigrationRepository,
) {
    suspend operator fun invoke(file: MigrationFile): Result<String> = dataMigrationRepository.resolveFilePath(file)
}
