package com.kintmin.domain.listening_stats.model

import com.kintmin.domain.audio_media.model.AudioMedia
import kotlinx.datetime.LocalDateTime

data class ListenedAudioMedia(
    val audioMedia: AudioMedia,
    val playCount: Int,
    val lastListenedTime: LocalDateTime,
)
