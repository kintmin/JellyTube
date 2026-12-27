package com.kintmin.domain.ear_training.model

import com.kintmin.domain.ear_training.model.EarTestLevel.ADVANCED
import com.kintmin.domain.ear_training.model.EarTestLevel.BEGINNER
import com.kintmin.domain.ear_training.model.EarTestLevel.INTERMEDIATE
import com.kintmin.musictheory.ChordKind

/** 조 안에서 맡은 자리로 부르는 화음. 딸림화음은 장조와 단조가 같다. [root] 와 [bass] 는 으뜸음에서 센 반음 수이고, [level] 부터 나온다. */
enum class ProgressionChord(val level: EarTestLevel, val root: Int, val kind: ChordKind, val bass: Int = root) {
    ONE(BEGINNER, root = 0, ChordKind.MAJOR),
    TWO(INTERMEDIATE, root = 2, ChordKind.MINOR),
    THREE(INTERMEDIATE, root = 4, ChordKind.MINOR),
    FOUR(BEGINNER, root = 5, ChordKind.MAJOR),
    FIVE(BEGINNER, root = 7, ChordKind.MAJOR),
    SIX(INTERMEDIATE, root = 9, ChordKind.MINOR),
    ONE_INVERTED(ADVANCED, root = 0, ChordKind.MAJOR, bass = 4),
    FIVE_INVERTED(ADVANCED, root = 7, ChordKind.MAJOR, bass = 11),
    TWO_SEVENTH(ADVANCED, root = 2, ChordKind.MINOR_7),
    FIVE_SEVENTH(ADVANCED, root = 7, ChordKind.DOMINANT_7),
    FIVE_OF_FIVE(ADVANCED, root = 2, ChordKind.DOMINANT_7),
    FIVE_OF_SIX(ADVANCED, root = 4, ChordKind.DOMINANT_7),
    MINOR_KEY_ONE(BEGINNER, root = 0, ChordKind.MINOR),
    MINOR_KEY_THREE(INTERMEDIATE, root = 3, ChordKind.MAJOR),
    MINOR_KEY_FOUR(BEGINNER, root = 5, ChordKind.MINOR),
    MINOR_KEY_SIX(INTERMEDIATE, root = 8, ChordKind.MAJOR),
    MINOR_KEY_SEVEN(INTERMEDIATE, root = 10, ChordKind.MAJOR),
    MINOR_KEY_ONE_INVERTED(ADVANCED, root = 0, ChordKind.MINOR, bass = 3),
    MINOR_KEY_TWO_SEVENTH(ADVANCED, root = 2, ChordKind.HALF_DIMINISHED_7),
}
