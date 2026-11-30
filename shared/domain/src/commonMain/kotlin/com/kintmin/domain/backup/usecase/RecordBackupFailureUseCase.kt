package com.kintmin.domain.backup.usecase

import com.kintmin.domain.app_setting.repository.AppSettingRepository
import com.kintmin.domain.backup.model.BackupFailureReason
import com.kintmin.domain.backup.repository.BackupRepository
import com.kintmin.domain.common.suspendRunCatching
import kotlinx.coroutines.flow.first

/** 폴더에 접근할 수 없게 된 순간에만 닫힌 첫 화면 안내를 되살린다. 이어지는 실패마다 되살리면 닫기가 소용없다. */
class RecordBackupFailureUseCase(
    private val backupRepository: BackupRepository,
    private val appSettingRepository: AppSettingRepository,
) {
    suspend operator fun invoke(nowMillis: Long, reason: BackupFailureReason): Result<Unit> = suspendRunCatching {
        val wasFolderUnavailable = backupRepository.getStatusFlow().first().isFolderUnavailable
        if (reason == BackupFailureReason.FOLDER_UNAVAILABLE && !wasFolderUnavailable) {
            appSettingRepository.resetBackupNoticeShown()
        }
        backupRepository.recordFailure(nowMillis, reason).getOrThrow()
    }
}
