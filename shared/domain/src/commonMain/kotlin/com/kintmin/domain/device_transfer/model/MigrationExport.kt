package com.kintmin.domain.device_transfer.model

/** 보내는 기기가 내놓는 것. [files] 에는 디스크에 실제로 있는 파일만 들어간다. */
data class MigrationExport(
    val snapshot: MigrationSnapshot,
    val files: List<MigrationFileEntry>,
    /** null 이면 설정을 옮기지 않는다. */
    val downloadSettings: MigrationDownloadSettings?,
    /** 기기를 통째로 옮기는 전송인지. 플레이리스트나 곡을 골라 보낸 것이면 거짓이다. */
    val isDeviceMove: Boolean = false,
)
