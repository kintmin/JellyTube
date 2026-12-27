package com.kintmin.domain.app_update.usecase

import com.kintmin.domain.app_update.model.AppRelease
import com.kintmin.domain.app_update.repository.AppUpdateRepository
import com.kintmin.domain.app_update.rule.AppVersionName
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

class CheckAppUpdateOncePerDayUseCase(
    private val appUpdateRepository: AppUpdateRepository,
) {
    suspend operator fun invoke(
        currentVersionName: String,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
    ): Result<AppRelease?> {
        val lastCheckMillis = appUpdateRepository.getLastCheckMillis()
        if (lastCheckMillis != null && dateOf(lastCheckMillis, timeZone) == dateOf(nowMillis, timeZone)) {
            return Result.success(null)
        }
        val latest = appUpdateRepository.fetchLatestUpdate().getOrElse { return Result.failure(it) }
        appUpdateRepository.updateLastCheckMillis(nowMillis)

        // 스토어의 새 버전은 그 스토어가 알린다.
        if (latest !is AppRelease || !AppVersionName.isNewer(latest.versionName, currentVersionName)) {
            return Result.success(null)
        }
        if (latest.versionName == appUpdateRepository.getIgnoredVersionName()) return Result.success(null)
        return Result.success(latest)
    }

    private fun dateOf(millis: Long, timeZone: TimeZone) =
        Instant.fromEpochMilliseconds(millis).toLocalDateTime(timeZone).date
}
