package com.kintmin.domain.device_transfer.usecase

import com.kintmin.domain.device_transfer.model.MigrationExport
import com.kintmin.domain.device_transfer.model.MigrationFile
import com.kintmin.domain.device_transfer.model.MigrationScope
import com.kintmin.domain.device_transfer.port.MigrationSendHandler
import com.kintmin.domain.device_transfer.repository.MigrationSendServerRepository
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.ErrorLog

class OpenMigrationSendUseCase(
    private val repository: MigrationSendServerRepository,
    private val exportMigrationData: ExportMigrationDataUseCase,
    private val resolveMigrationFilePath: ResolveMigrationFilePathUseCase,
    private val appLog: AppLog,
) {
    operator fun invoke(scope: MigrationScope) = repository.open(
        object : MigrationSendHandler {
            override suspend fun export(): Result<MigrationExport> = exportMigrationData(scope)
                .onFailure { appLog.sendErrorLog(ErrorLog(LogTag.DEVICE_TRANSFER, "이전 보내기 목록 만들기 실패", it)) }

            override suspend fun resolveFilePath(file: MigrationFile): Result<String> = resolveMigrationFilePath(file)
        },
    )
}
