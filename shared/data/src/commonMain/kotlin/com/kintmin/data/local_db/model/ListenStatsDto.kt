package com.kintmin.data.local_db.model

import androidx.room.Embedded

data class ListenSummaryDto(
    val listenedMs: Long,
    val playCount: Int,
    val audioMediaCount: Int,
)

data class AudioMediaListeningDto(
    val listenedMs: Long,
    val playCount: Int,
)

data class ListenedAudioMediaDto(
    @Embedded val audioMedia: AudioMediaEntity,
    val playCount: Int,
    val lastStartedAt: Long,
)

data class ListenedPlaylistDto(
    @Embedded val playlist: PlaylistEntity,
    val listenedMs: Long,
    val playCount: Int,
)

data class ListenRecordDto(
    val startedAt: Long,
    val playlistId: Int?,
    val listenedMs: Long,
)
