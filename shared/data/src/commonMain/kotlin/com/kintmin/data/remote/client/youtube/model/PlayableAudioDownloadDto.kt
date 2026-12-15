package com.kintmin.data.remote.client.youtube.model

data class PlayableAudioDownloadDto(
    val audioFileNameWithExt: String,
    /** 초. 모르면 빈 문자열. */
    val duration: String,
)
