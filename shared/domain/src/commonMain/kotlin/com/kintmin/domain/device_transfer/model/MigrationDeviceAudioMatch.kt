package com.kintmin.domain.device_transfer.model

/** 이 기기에서 같은 파일을 찾았다. [imageFileName] 은 그 파일에서 꺼내 임시 공간에 둔 그림이다. */
data class MigrationDeviceAudioMatch(
    val imageFileName: String?,
)
