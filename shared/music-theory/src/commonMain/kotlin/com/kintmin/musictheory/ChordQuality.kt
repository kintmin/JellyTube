package com.kintmin.musictheory

/** 3도로 쌓은 화음의 바탕. 그 위에 무엇을 더 얹어도 어디로 가려는지는 여기서 갈린다. */
enum class ChordQuality {
    MAJOR,
    MINOR,

    /** 장3도와 단7도가 함께 있어 그 사이의 트라이톤이 풀리려 한다. */
    DOMINANT,
    DIMINISHED,
    AUGMENTED,
}
