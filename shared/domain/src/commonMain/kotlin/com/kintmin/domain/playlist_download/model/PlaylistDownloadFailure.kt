package com.kintmin.domain.playlist_download.model

import com.kintmin.domain.audio_media.model.DownloadFailureCause

data class PlaylistDownloadFailure(
    val title: String,
    val cause: DownloadFailureCause,
)
