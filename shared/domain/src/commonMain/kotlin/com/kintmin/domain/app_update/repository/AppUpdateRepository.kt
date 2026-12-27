package com.kintmin.domain.app_update.repository

import com.kintmin.domain.app_update.model.AppUpdate

interface AppUpdateRepository {
    /** 설치 파일 릴리스는 지금 버전과 상관없이 최신 것을, 스토어는 새 버전이 있을 때만 준다. */
    suspend fun fetchLatestUpdate(): Result<AppUpdate?>

    suspend fun getLastCheckMillis(): Long?

    suspend fun updateLastCheckMillis(millis: Long): Result<Unit>

    suspend fun getIgnoredVersionName(): String?

    suspend fun updateIgnoredVersionName(versionName: String): Result<Unit>
}
