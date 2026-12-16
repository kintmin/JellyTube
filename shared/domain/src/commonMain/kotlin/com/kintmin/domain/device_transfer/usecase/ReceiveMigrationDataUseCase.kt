package com.kintmin.domain.device_transfer.usecase

import com.kintmin.domain.audio_media.usecase.CleanupAnomalousDataUseCase
import com.kintmin.domain.device_transfer.model.MigrationChoice
import com.kintmin.domain.device_transfer.model.MigrationEndpoint
import com.kintmin.domain.device_transfer.model.MigrationPreview
import com.kintmin.domain.device_transfer.model.MigrationProgress
import com.kintmin.domain.device_transfer.model.MigrationStage
import com.kintmin.domain.device_transfer.model.MigrationSummary

/** 받는 기기의 이전 한 번. 잔여물 정리 뒤 가져온다. */
class ReceiveMigrationDataUseCase(
    private val cleanupAnomalousDataUseCase: CleanupAnomalousDataUseCase,
    private val importMigrationDataUseCase: ImportMigrationDataUseCase,
) {
    suspend operator fun invoke(
        endpoint: MigrationEndpoint,
        token: String,
        onProgress: (MigrationProgress) -> Unit,
        confirm: suspend (MigrationPreview) -> MigrationChoice?,
    ): Result<MigrationSummary> {
        onProgress(MigrationProgress(MigrationStage.CLEANUP))
        cleanupAnomalousDataUseCase()
        return importMigrationDataUseCase(endpoint, token, onProgress, confirm)
    }
}
