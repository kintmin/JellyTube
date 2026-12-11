package com.kintmin.domain.listening_stats.model

/** 시간대·달로 묶기 위한 원자료. 묶는 것은 읽는 쪽이 지금의 시간대로 한다. */
data class ListenRecord(
    val startedAtMillis: Long,
    val playlistId: Int?,
    val listenedMillis: Long,
)
