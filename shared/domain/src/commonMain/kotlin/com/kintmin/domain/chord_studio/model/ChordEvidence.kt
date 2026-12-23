package com.kintmin.domain.chord_studio.model

/** 화음과 연결, 변주에 느낌이나 시대, 장르를 붙인 근거. */
enum class ChordEvidence {
    /** 화음 하나만 들려주고 사람들에게 느낌을 매기게 한 연구. */
    STUDY,

    /** 많은 곡의 화음을 센 연구. */
    STATISTICS,

    /** 악보나 이론서, 백과사전으로 확인되는 사실. */
    LITERATURE,

    /** 영화나 오페라의 어떤 장면에 쓰였는지 살핀 연구. */
    ANALYSIS,

    /** 음악에서 흔히 쓰여 온 방식. */
    CONVENTION,

    /** 자료를 찾지 못해 우리가 붙인 것. */
    PROPOSAL,
}
