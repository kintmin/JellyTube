package com.kintmin.domain.playback.model

import kotlin.time.Duration

data class RepeatRangeState(
    val mediaId: String? = null,
    val startDuration: Duration? = null,
    val endDuration: Duration? = null,
)
