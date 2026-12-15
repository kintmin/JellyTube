package com.kintmin.domain.listen_history.model

enum class ListenedAudioMediaKind {
    /** 최근에 많이 들은 곡. */
    TOP,

    /** 들은 적은 있지만 한동안 듣지 않은 곡. */
    STALE,

    /** 한 번도 듣지 않은 곡. */
    UNHEARD,
}
