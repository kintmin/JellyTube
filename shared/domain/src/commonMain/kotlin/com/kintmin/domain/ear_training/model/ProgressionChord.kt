package com.kintmin.domain.ear_training.model

import com.kintmin.musictheory.ChordKind

/** 조 안에서 맡은 자리로 부르는 화음. 딸림화음은 장조와 단조가 같다. [root] 와 [bass] 는 으뜸음에서 센 반음 수다. */
enum class ProgressionChord(val root: Int, val kind: ChordKind, val bass: Int = root) {
    ONE(root = 0, ChordKind.MAJOR),
    TWO(root = 2, ChordKind.MINOR),
    THREE(root = 4, ChordKind.MINOR),
    FOUR(root = 5, ChordKind.MAJOR),
    FIVE(root = 7, ChordKind.MAJOR),
    SIX(root = 9, ChordKind.MINOR),
    ONE_INVERTED(root = 0, ChordKind.MAJOR, bass = 4),
    FIVE_INVERTED(root = 7, ChordKind.MAJOR, bass = 11),
    TWO_SEVENTH(root = 2, ChordKind.MINOR_7),
    FIVE_SEVENTH(root = 7, ChordKind.DOMINANT_7),
    FIVE_OF_FIVE(root = 2, ChordKind.DOMINANT_7),
    FIVE_OF_SIX(root = 4, ChordKind.DOMINANT_7),
    MINOR_KEY_ONE(root = 0, ChordKind.MINOR),
    MINOR_KEY_THREE(root = 3, ChordKind.MAJOR),
    MINOR_KEY_FOUR(root = 5, ChordKind.MINOR),
    MINOR_KEY_SIX(root = 8, ChordKind.MAJOR),
    MINOR_KEY_SEVEN(root = 10, ChordKind.MAJOR),
    MINOR_KEY_ONE_INVERTED(root = 0, ChordKind.MINOR, bass = 3),
    MINOR_KEY_TWO_SEVENTH(root = 2, ChordKind.HALF_DIMINISHED_7),
}
