package com.kintmin.data.remote.store

/** 앱을 내려받은 스토어에 묻는다. 스토어마다 묻는 길이 달라 플랫폼이 구현한다. */
internal interface StoreUpdateDataSource {

    /** 새 버전이 있으면 그 스토어 페이지 주소, 최신이면 null. */
    suspend fun fetchUpdatePageUrl(): Result<String?>
}
