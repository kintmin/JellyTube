package com.kintmin.musictheory

import com.kintmin.musictheory.Interval.Companion.AUGMENTED_FIFTH
import com.kintmin.musictheory.Interval.Companion.AUGMENTED_FOURTH
import com.kintmin.musictheory.Interval.Companion.AUGMENTED_SIXTH
import com.kintmin.musictheory.Interval.Companion.DIMINISHED_FIFTH
import com.kintmin.musictheory.Interval.Companion.MAJOR_SECOND
import com.kintmin.musictheory.Interval.Companion.MAJOR_SEVENTH
import com.kintmin.musictheory.Interval.Companion.MAJOR_SIXTH
import com.kintmin.musictheory.Interval.Companion.MAJOR_THIRD
import com.kintmin.musictheory.Interval.Companion.MINOR_SECOND
import com.kintmin.musictheory.Interval.Companion.MINOR_SEVENTH
import com.kintmin.musictheory.Interval.Companion.MINOR_SIXTH
import com.kintmin.musictheory.Interval.Companion.MINOR_THIRD
import com.kintmin.musictheory.Interval.Companion.PERFECT_FIFTH
import com.kintmin.musictheory.Interval.Companion.PERFECT_FOURTH
import com.kintmin.musictheory.Interval.Companion.UNISON

/**
 * 음계. [degrees] 는 으뜸음에서 잰 거리를 낮은 음부터 담는다. [characteristic] 은 이웃한 음계와 갈리게 하는 음이고,
 * 5음 음계와 온음음계는 든 음이 아니라 빠진 음으로 갈리므로 없다.
 */
enum class Scale(val characteristic: Interval?, vararg degrees: Interval) {
    IONIAN(MAJOR_THIRD, UNISON, MAJOR_SECOND, MAJOR_THIRD, PERFECT_FOURTH, PERFECT_FIFTH, MAJOR_SIXTH, MAJOR_SEVENTH),
    DORIAN(MAJOR_SIXTH, UNISON, MAJOR_SECOND, MINOR_THIRD, PERFECT_FOURTH, PERFECT_FIFTH, MAJOR_SIXTH, MINOR_SEVENTH),
    PHRYGIAN(MINOR_SECOND, UNISON, MINOR_SECOND, MINOR_THIRD, PERFECT_FOURTH, PERFECT_FIFTH, MINOR_SIXTH, MINOR_SEVENTH),
    LYDIAN(AUGMENTED_FOURTH, UNISON, MAJOR_SECOND, MAJOR_THIRD, AUGMENTED_FOURTH, PERFECT_FIFTH, MAJOR_SIXTH, MAJOR_SEVENTH),
    MIXOLYDIAN(MINOR_SEVENTH, UNISON, MAJOR_SECOND, MAJOR_THIRD, PERFECT_FOURTH, PERFECT_FIFTH, MAJOR_SIXTH, MINOR_SEVENTH),
    AEOLIAN(MINOR_THIRD, UNISON, MAJOR_SECOND, MINOR_THIRD, PERFECT_FOURTH, PERFECT_FIFTH, MINOR_SIXTH, MINOR_SEVENTH),
    LOCRIAN(DIMINISHED_FIFTH, UNISON, MINOR_SECOND, MINOR_THIRD, PERFECT_FOURTH, DIMINISHED_FIFTH, MINOR_SIXTH, MINOR_SEVENTH),
    HARMONIC_MINOR(MAJOR_SEVENTH, UNISON, MAJOR_SECOND, MINOR_THIRD, PERFECT_FOURTH, PERFECT_FIFTH, MINOR_SIXTH, MAJOR_SEVENTH),

    /** 올라갈 때의 모양이다. */
    MELODIC_MINOR(MAJOR_SEVENTH, UNISON, MAJOR_SECOND, MINOR_THIRD, PERFECT_FOURTH, PERFECT_FIFTH, MAJOR_SIXTH, MAJOR_SEVENTH),
    PENTATONIC(null, UNISON, MAJOR_SECOND, MAJOR_THIRD, PERFECT_FIFTH, MAJOR_SIXTH),
    BLUES(DIMINISHED_FIFTH, UNISON, MINOR_THIRD, PERFECT_FOURTH, DIMINISHED_FIFTH, PERFECT_FIFTH, MINOR_SEVENTH),
    WHOLE_TONE(null, UNISON, MAJOR_SECOND, MAJOR_THIRD, AUGMENTED_FOURTH, AUGMENTED_FIFTH, AUGMENTED_SIXTH),

    /** 반음부터 시작해 온음과 번갈아 나온다. */
    OCTATONIC(
        MINOR_SECOND,
        UNISON, MINOR_SECOND, MINOR_THIRD, MAJOR_THIRD, AUGMENTED_FOURTH, PERFECT_FIFTH, MAJOR_SIXTH, MINOR_SEVENTH,
    ),
    ;

    val degrees: List<Interval> = degrees.toList()

    /** 으뜸음을 0 으로 본 음의 종류. */
    val pitchClasses: Set<Int> = degrees.map { it.semitones }.toSet()
}
