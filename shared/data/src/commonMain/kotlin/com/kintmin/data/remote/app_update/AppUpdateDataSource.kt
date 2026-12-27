package com.kintmin.data.remote.app_update

import com.kintmin.domain.app_update.model.AppUpdate

/** 새 버전을 어디에 묻는지는 출시 버전이 정한다 — 개인용은 GitHub 릴리스, 스토어 버전은 앱을 내려받은 스토어다. */
internal interface AppUpdateDataSource {
    suspend fun fetchLatestUpdate(): Result<AppUpdate?>
}
