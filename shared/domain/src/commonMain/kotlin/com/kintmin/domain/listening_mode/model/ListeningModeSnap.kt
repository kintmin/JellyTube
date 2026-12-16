package com.kintmin.domain.listening_mode.model

/** 가운데에 붙인 결과. [isCenteredX]·[isCenteredY] 는 그 축에서 가운데에 붙었는지다. */
data class ListeningModeSnap(
    val panel: ListeningModePanel,
    val isCenteredX: Boolean,
    val isCenteredY: Boolean,
)
