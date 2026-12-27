package com.kintmin.domain.chord_studio.model

/** 펼친 곡에서 구간 하나가 맡은 일. */
enum class SongPartKind {
    INTRO,

    /** 만든 토막 그대로. */
    THEME,

    /** 다른 흐름 위에서 더 높이 부른다. */
    CONTRAST,

    /** 또 다른 흐름 위에서 성기게 부른다. */
    EPISODE,

    /** 반음 올린 [CONTRAST]. */
    LIFTED_CONTRAST,
    ORNAMENTED,

    /** 장조면 단조로, 단조면 장조로 바꾼 것. */
    OTHER_MODE,
    FULLER,
    OUTRO,
}
