package com.kintmin.data.remote.client.youtube.transfer

data class PlayableAudioDownloadDto(
    val audioFileNameWithExt: String,
    /** 초. 모르면 빈 문자열. */
    val duration: String,
)
