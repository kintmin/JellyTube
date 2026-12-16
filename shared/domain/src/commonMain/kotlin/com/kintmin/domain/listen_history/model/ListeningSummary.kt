package com.kintmin.domain.listen_history.model

import kotlin.time.Duration

data class ListeningSummary(
    val listened: Duration,
    val playCount: Int,
    val audioMediaCount: Int,
)
