package com.kintmin.domain.app_update.model

/** 앱을 내려받은 스토어에 새 버전이 있다. 업데이트는 그 스토어 페이지에서 받는다. */
data class StoreUpdate(
    val storePageUrl: String,
) : AppUpdate
