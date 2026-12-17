package com.kintmin.domain.listen_history.model

import kotlin.time.Duration

data class AudioMediaListening(
    val playCount: Int,
    val listened: Duration,
)
