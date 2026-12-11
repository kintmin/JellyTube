package com.kintmin.domain.listening_stats.model

import kotlin.time.Duration

data class ListeningSummary(
    val listened: Duration,
    val playCount: Int,
    val audioMediaCount: Int,
)
