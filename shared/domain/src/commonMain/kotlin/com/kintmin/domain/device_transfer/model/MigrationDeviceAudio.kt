package com.kintmin.domain.device_transfer.model

/** 원본을 앱이 갖지 않고 기기 파일을 가리키는 곡의 그 파일. [uri] 는 쓴 기기의 것이라 [sha256] 이 맞을 때만 같은 파일이다. */
data class MigrationDeviceAudio(
    val uri: String,
    val sha256: String,
)
