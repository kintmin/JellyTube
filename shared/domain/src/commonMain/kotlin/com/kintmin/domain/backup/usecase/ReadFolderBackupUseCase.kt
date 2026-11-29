package com.kintmin.domain.backup.usecase

import com.kintmin.domain.backup.model.BackupContent
import com.kintmin.domain.backup.repository.BackupRepository
import com.kintmin.log.AppLog
import com.kintmin.log.model.ErrorLog

class ReadFolderBackupUseCase(
    private val backupRepository: BackupRepository,
    private val appLog: AppLog,
) {
    suspend operator fun invoke(fileName: String): Result<BackupContent?> = backupRepository.readFolderBackup(fileName)
        .onFailure { appLog.sendErrorLog(ErrorLog(LOG_TAG, "백업 읽기 실패: $fileName", it)) }
}

private const val LOG_TAG = "ReadFolderBackupUseCase"
