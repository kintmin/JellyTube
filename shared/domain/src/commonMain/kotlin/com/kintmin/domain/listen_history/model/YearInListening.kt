package com.kintmin.domain.listen_history.model

import kotlin.time.Duration

data class YearInListening(
    val year: Int,
    val summary: ListeningSummary,
    val topAudioMedias: List<ListenedAudioMedia>,
    val topPlaylists: List<ListenedPlaylist>,
    /** 1월부터 12월까지. */
    val listenedByMonth: List<Duration>,
)
