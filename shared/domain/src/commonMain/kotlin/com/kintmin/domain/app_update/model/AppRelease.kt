package com.kintmin.domain.app_update.model

/** 설치 파일을 직접 받는 새 버전. */
data class AppRelease(
    val versionName: String,
    val downloadUrl: String,
) : AppUpdate
