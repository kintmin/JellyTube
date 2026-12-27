package com.kintmin.domain.app_update.usecase

import com.kintmin.domain.app_update.model.AppRelease
import com.kintmin.domain.app_update.model.AppUpdate
import com.kintmin.domain.app_update.model.StoreUpdate
import com.kintmin.domain.app_update.repository.AppUpdateRepository
import com.kintmin.domain.app_update.rule.AppVersionName

class CheckAppUpdateUseCase(
    private val appUpdateRepository: AppUpdateRepository,
) {
    suspend operator fun invoke(currentVersionName: String): Result<AppUpdate?> =
        appUpdateRepository.fetchLatestUpdate().map { latest ->
            when (latest) {
                is AppRelease -> latest.takeIf { AppVersionName.isNewer(it.versionName, currentVersionName) }
                is StoreUpdate -> latest
                null -> null
            }
        }
}
