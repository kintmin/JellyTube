package com.kintmin.domain.listening_mode.model

/** 감상모드에 직접 넣은 글씨 한 줄. */
data class ListeningModeText(
    val id: Long,
    val content: String,
    val panel: ListeningModePanel,
)
