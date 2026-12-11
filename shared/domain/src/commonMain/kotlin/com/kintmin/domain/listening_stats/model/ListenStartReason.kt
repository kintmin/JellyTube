package com.kintmin.domain.listening_stats.model

/** 한 번의 듣기가 어떻게 시작됐는지. 나중에 다시 알아낼 수 없는 사실이라 기록에 남긴다. */
enum class ListenStartReason {
    USER_SELECTED,
    AUTO_ADVANCE,
    REPEAT,
}
