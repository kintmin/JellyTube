package com.kintmin.domain.backup.usecase

import com.kintmin.domain.backup.repository.BackupRepository
import kotlinx.coroutines.flow.Flow

class FetchBackupNoticeShownFlowUseCase(
    private val backupRepository: BackupRepository,
) {
    operator fun invoke(): Flow<Boolean> = backupRepository.getHasShownBackupNoticeFlow()
}
