package com.kintmin.musictheory

/** 화음을 무엇으로 쌓았는가. 몇 층까지 쌓았는지(7, 9, 11, 13)와는 다른 축이다. */
enum class ChordStack {
    THIRDS,
    FOURTHS_AND_FIFTHS,

    /** 이웃한 음을 뭉친 톤 클러스터. */
    SECONDS,

    /** 서로 다른 화음이나 음정을 겹친 것. */
    LAYERS,
}
