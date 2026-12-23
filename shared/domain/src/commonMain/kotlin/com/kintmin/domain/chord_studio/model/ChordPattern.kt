package com.kintmin.domain.chord_studio.model

/** 화음을 치는 방식. */
enum class ChordPattern {
    BLOCK,
    ARPEGGIO,
    PULSE,
    WALTZ,

    /** 같은 음형 둘을 조금 다른 빠르기로 겹쳐 점점 어긋나게 한다. */
    PHASE,
}
