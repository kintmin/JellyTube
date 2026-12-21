package com.kintmin.data.remote.store

import android.content.Context
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.install.model.UpdateAvailability
import com.google.android.play.core.ktx.requestAppUpdateInfo
import com.kintmin.domain.common.suspendRunCatching

/** Play 에서 설치한 앱에서만 답한다. 직접 설치한 빌드에서는 실패한다. */
internal class PlayStoreUpdateDataSource(
    private val context: Context,
) : StoreUpdateDataSource {

    override suspend fun fetchUpdatePageUrl(): Result<String?> = suspendRunCatching {
        val info = AppUpdateManagerFactory.create(context).requestAppUpdateInfo()
        if (info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE) {
            "https://play.google.com/store/apps/details?id=${context.packageName}"
        } else {
            null
        }
    }
}
