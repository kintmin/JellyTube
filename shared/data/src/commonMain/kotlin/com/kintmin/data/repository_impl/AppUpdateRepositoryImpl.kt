package com.kintmin.data.repository_impl

import com.kintmin.data.local_datastore.DatastoreUtil
import com.kintmin.data.local_datastore.PreferencesKey
import com.kintmin.data.remote.app_update.AppUpdateDataSource
import com.kintmin.domain.app_update.model.AppUpdate
import com.kintmin.domain.app_update.repository.AppUpdateRepository
import kotlinx.coroutines.flow.first

internal class AppUpdateRepositoryImpl(
    private val appUpdateDataSource: AppUpdateDataSource,
    private val datastoreUtil: DatastoreUtil,
) : AppUpdateRepository {

    override suspend fun fetchLatestUpdate(): Result<AppUpdate?> = appUpdateDataSource.fetchLatestUpdate()

    override suspend fun getLastCheckMillis(): Long? =
        datastoreUtil.getData(PreferencesKey.AppUpdateLastCheckMillis).first()

    override suspend fun updateLastCheckMillis(millis: Long): Result<Unit> =
        datastoreUtil.updateData(PreferencesKey.AppUpdateLastCheckMillis, millis)

    override suspend fun getIgnoredVersionName(): String? =
        datastoreUtil.getData(PreferencesKey.AppUpdateIgnoredVersionName).first()

    override suspend fun updateIgnoredVersionName(versionName: String): Result<Unit> =
        datastoreUtil.updateData(PreferencesKey.AppUpdateIgnoredVersionName, versionName)
}
