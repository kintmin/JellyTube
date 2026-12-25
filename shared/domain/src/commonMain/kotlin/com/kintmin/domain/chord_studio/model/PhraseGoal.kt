package com.kintmin.domain.chord_studio.model

/** 한꺼번에 이은 화음이 어디로 가는가. */
enum class PhraseGoal {
    /** 지나온 흐름의 뒤 절반. */
    SECOND_HALF,

    /** 곡의 처음으로 돌아간다. */
    OPENING,

    /** 마지막 화음을 2도로 보고 5도를 거쳐 1도에서 맺는다. */
    TWO_FIVE_ONE,

    /** 다른 흐름의 앞 절반. */
    NEW_FLOW,
}
