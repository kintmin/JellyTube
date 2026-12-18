package com.kintmin.domain.device_transfer.model

/** 이전 대상 음원 한 행. 파일은 경로가 아니라 이름이다 — 두 기기의 저장 위치가 다르다. */
data class MigrationAudioMedia(
    val id: Int,
    val source: String,
    val name: String,
    val artist: String,
    val description: String,
    val rawAudioDurationSeconds: Long?,
    val audioFileName: String,
    val imageFileName: String?,
    val lyricFileName: String?,
    val tjKaraokeNumber: String?,
    val editedAudioFileName: String?,
    val editedAudioDurationSeconds: Long?,
    val createdTimeMillis: Long,
    val lyricsEditedTimeMillis: Long? = null,
    val audioEditedTimeMillis: Long? = null,
    /** 있으면 [audioFileName] 은 앱 파일이 아니다. 기기 간 이전으로 받은 곡은 앱 파일이 되므로 비운다. */
    val deviceAudio: MigrationDeviceAudio? = null,
)
