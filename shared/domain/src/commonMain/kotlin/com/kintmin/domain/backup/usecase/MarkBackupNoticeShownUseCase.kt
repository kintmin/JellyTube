package com.kintmin.domain.backup.usecase

import com.kintmin.domain.backup.repository.BackupRepository


class MarkBackupNoticeShownUseCase constructor(
    private val backupRepository: BackupRepository,
) {
    suspend operator fun invoke(): Result<Unit> = backupRepository.markBackupNoticeShown()
}
