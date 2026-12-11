package com.kintmin.domain.listening_stats.model

import com.kintmin.domain.playlist.model.Playlist
import kotlin.time.Duration

data class ListenedPlaylist(
    val playlist: Playlist,
    val listened: Duration,
    val playCount: Int,
)
