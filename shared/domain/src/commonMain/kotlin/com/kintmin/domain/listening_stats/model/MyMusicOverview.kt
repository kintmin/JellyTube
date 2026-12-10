package com.kintmin.domain.listening_stats.model

data class MyMusicOverview(
    val monthSummary: ListeningSummary,
    val audioMediaCountByKind: Map<ListenedAudioMediaKind, Int>,
    /** 그 시간대에 가장 오래 들은 플레이리스트. 들은 것이 없는 시간대는 빠져 있다. */
    val favoriteByDayPart: Map<DayPart, ListenedPlaylist>,
)
