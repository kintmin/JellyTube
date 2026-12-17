package com.kintmin.domain.listen_history.model

import com.kintmin.domain.audio_media.model.AudioMedia
import kotlinx.datetime.LocalDateTime

data class ListenedAudioMedia(
    val audioMedia: AudioMedia,
    val playCount: Int,
    val lastListenedTime: LocalDateTime,
)
