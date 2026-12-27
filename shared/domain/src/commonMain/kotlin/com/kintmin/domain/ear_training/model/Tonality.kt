package com.kintmin.domain.ear_training.model

import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import com.kintmin.musictheory.Scale

/**
 * 장조와 단조. [tonicKey] 는 으뜸음의 계이름이 도에서 떨어진 반음 수다. [leadingScale] 은 [scale] 의 일곱째 음을 으뜸음으로
 * 끌리게 반음 올린 것이고, 장조는 이미 그렇다.
 */
enum class Tonality(val tonicKey: Int, val scale: Scale, val leadingScale: Scale) {
    MAJOR(tonicKey = 0, scale = Scale.IONIAN, leadingScale = Scale.IONIAN),
    MINOR(tonicKey = 9, scale = Scale.AEOLIAN, leadingScale = Scale.HARMONIC_MINOR),
    ;

    /** 이 조에서 나오는 계이름. 도에서 센 반음 수(0~11)다. */
    val keys: Set<Int> = (scale.pitchClasses + leadingScale.pitchClasses).map(::keyOf).toSet()

    /** 으뜸음에서 [fromTonic] 반음 떨어진 음의 계이름. */
    fun keyOf(fromTonic: Int): Int = (tonicKey + fromTonic).mod(SEMITONES_PER_OCTAVE)

    /** 계이름 [key] 가 으뜸음에서 올라간 반음 수(0~11). */
    fun fromTonic(key: Int): Int = (key - tonicKey).mod(SEMITONES_PER_OCTAVE)
}
