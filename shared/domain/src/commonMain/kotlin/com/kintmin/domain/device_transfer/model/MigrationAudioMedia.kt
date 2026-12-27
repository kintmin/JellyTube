package com.kintmin.domain.device_transfer.model

/** 이전 대상 음원 한 행. 파일은 경로가 아니라 이름이다 — 두 기기의 저장 위치가 다르다. */
data class MigrationAudioMedia(
    val id: Int,
    val source: String,
    val name: String,
    val artist: String,
    val description: String,
    val rawAudioDurationSeconds: Long?,
    val audioFile: MigrationAudioFile,
    val imageFileName: String?,
    val lyricFileName: String?,
    val tjKaraokeNumber: String?,
    val editedAudioFileName: String?,
    val editedAudioDurationSeconds: Long?,
    val createdTimeMillis: Long,
    val lyricsEditedTimeMillis: Long? = null,
    val audioEditedTimeMillis: Long? = null,
    val thumbnailEditedTimeMillis: Long? = null,
) {
    /** 임시 공간을 거쳐 옮겨 올 음원. 기기 파일을 가리키는 곡은 옮길 파일이 없다. */
    val appAudioFile: MigrationFile?
        get() = (audioFile as? MigrationAudioFile.App)?.let { MigrationFile(MigrationFileKind.AUDIO, it.name) }
}
