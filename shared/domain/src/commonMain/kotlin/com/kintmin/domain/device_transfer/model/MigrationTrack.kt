package com.kintmin.domain.device_transfer.model

data class MigrationTrack(
    val playlistId: Int,
    val audioMediaId: Int,
    val sequence: Int,
    /** 플레이리스트에 담은 시각. 옛 백업에는 없다. */
    val createdTimeMillis: Long? = null,
)
