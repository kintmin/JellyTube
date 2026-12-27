package com.kintmin.data.remote.store

import android.content.Context
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.install.model.UpdateAvailability
import com.google.android.play.core.ktx.requestAppUpdateInfo
import com.kintmin.data.remote.app_update.AppUpdateDataSource
import com.kintmin.domain.app_update.model.AppUpdate
import com.kintmin.domain.app_update.model.StoreUpdate
import com.kintmin.domain.common.suspendRunCatching

/** Play 에서 설치한 앱에서만 답한다. 직접 설치한 빌드에서는 실패한다. */
internal class PlayStoreUpdateDataSource(
    private val context: Context,
) : AppUpdateDataSource {

    override suspend fun fetchLatestUpdate(): Result<AppUpdate?> = suspendRunCatching {
        val info = AppUpdateManagerFactory.create(context).requestAppUpdateInfo()
        if (info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE) {
            StoreUpdate("https://play.google.com/store/apps/details?id=${context.packageName}")
        } else {
            null
        }
    }
}
