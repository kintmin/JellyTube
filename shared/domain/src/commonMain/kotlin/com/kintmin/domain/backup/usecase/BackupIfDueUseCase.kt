package com.kintmin.domain.backup.usecase

import com.kintmin.domain.backup.model.BackupOutcome
import com.kintmin.domain.backup.repository.BackupRepository
import com.kintmin.domain.backup.rule.BackupSchedule
import kotlinx.coroutines.flow.first
import kotlinx.datetime.TimeZone

/** 저절로 도는 백업. 쓸 때가 아니면 아무것도 하지 않고 null 을 돌려준다. */
class BackupIfDueUseCase(
    private val backupRepository: BackupRepository,
    private val backupNowUseCase: BackupNowUseCase,
) {
    suspend operator fun invoke(
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
    ): Result<BackupOutcome?> {
        val status = backupRepository.getStatusFlow().first()
        if (status.folder == null) return Result.success(null)
        if (!BackupSchedule.isDue(status.lastSuccessMillis, nowMillis, timeZone)) return Result.success(null)
        // 폴더에 쓸 수 없는 동안 앱이 내려갈 때마다 다시 만들지 않는다.
        if (status.lastFailureMillis?.let { !BackupSchedule.isDue(it, nowMillis, timeZone) } == true) return Result.success(null)
        return backupNowUseCase(nowMillis)
    }
}
