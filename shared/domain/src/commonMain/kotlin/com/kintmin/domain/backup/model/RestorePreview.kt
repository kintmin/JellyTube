package com.kintmin.domain.backup.model

data class RestorePreview(
    val createdAtMillis: Long,
    val totalCount: Int,
    val alreadyOnDeviceCount: Int,
    val redownloadCount: Int,
    /** 기기 파일을 가리키던 곡. 이 기기에 같은 파일이 있으면 잇고, 없으면 원본 주소가 유튜브일 때만 다시 받는다. */
    val deviceAudioCount: Int,
    /** 원본이 유튜브 주소가 아니라 다시 받을 수 없는 곡. */
    val notRestorableCount: Int,
    val estimatedDownloadBytes: Long,
)
