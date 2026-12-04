package com.kintmin.domain.app_setting.model

/** 감상모드에 직접 넣은 글씨 한 줄. [id] 는 지우고 다시 넣어도 다른 글씨와 겹치지 않는다. */
data class ListeningModeText(
    val id: Long,
    val content: String,
    val panel: ListeningModePanel,
)
