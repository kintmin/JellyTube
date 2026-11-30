package com.kintmin.domain.backup.usecase

import com.kintmin.domain.backup.model.FolderBackup
import com.kintmin.domain.backup.repository.BackupRepository
import com.kintmin.log.AppLog
import com.kintmin.log.model.ErrorLog

class FetchFolderBackupsUseCase(
    private val backupRepository: BackupRepository,
    private val appLog: AppLog,
) {
    suspend operator fun invoke(): Result<List<FolderBackup>> = backupRepository.listFolderBackups()
        .onFailure { appLog.sendErrorLog(ErrorLog(LOG_TAG, "백업 폴더 목록 읽기 실패", it)) }
}

private const val LOG_TAG = "FetchFolderBackupsUseCase"
