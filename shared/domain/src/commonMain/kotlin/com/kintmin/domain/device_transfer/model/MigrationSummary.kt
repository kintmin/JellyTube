package com.kintmin.domain.device_transfer.model

data class MigrationSummary(
    val newAudioMediaCount: Int,
    val newPlaylistCount: Int,
    /** 재생할 수 없는 형식이라 원본에서 다시 받아 넣은 곡 수. */
    val redownloadedCount: Int,
    val failures: List<MigrationFailure>,
    val newMelodyProjectCount: Int = 0,
)
