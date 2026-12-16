package com.kintmin.data.local_file.model

/** [folder] 는 기기 저장소 안에서 파일이 놓인 폴더다. 사용자에게 그대로 보인다. */
data class DeviceAudioFileDto(
    val uri: String,
    val folder: String,
)
