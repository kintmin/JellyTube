package com.kintmin.domain.backup.usecase

import com.kintmin.domain.backup.model.BackupFailureReason
import com.kintmin.domain.backup.model.BackupFolderUnavailableException
import com.kintmin.domain.backup.model.FolderBackup
import com.kintmin.domain.backup.repository.BackupRepository
import com.kintmin.log.AppLog
import com.kintmin.log.model.ErrorLog

/** 읽다가 폴더에 접근할 수 없으면 백업 실패로 적는다. 읽을 수 없는 폴더에는 쓸 수도 없다. */
class FetchFolderBackupsUseCase(
    private val backupRepository: BackupRepository,
    private val recordBackupFailureUseCase: RecordBackupFailureUseCase,
    private val appLog: AppLog,
) {
    suspend operator fun invoke(nowMillis: Long): Result<List<FolderBackup>> = backupRepository.listFolderBackups()
        .onFailure {
            appLog.sendErrorLog(ErrorLog(LOG_TAG, "백업 폴더 목록 읽기 실패", it))
            if (it is BackupFolderUnavailableException) recordBackupFailureUseCase(nowMillis, BackupFailureReason.FOLDER_UNAVAILABLE)
        }
}

private const val LOG_TAG = "FetchFolderBackupsUseCase"
