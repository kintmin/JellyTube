package com.kintmin.domain.ear_training.model

import com.kintmin.domain.ear_training.model.EarTestLevel.ADVANCED
import com.kintmin.domain.ear_training.model.EarTestLevel.BEGINNER
import com.kintmin.domain.ear_training.model.EarTestLevel.INTERMEDIATE
import com.kintmin.musictheory.Interval

/**
 * 두 음 사이의 거리로 고르는 답. [level] 부터 나온다. [lowFromDo] 는 장조에서 이 음정이 놓이는 자리 하나로, 낮은 음이 도에서
 * 떨어진 반음 수다.
 */
enum class EarInterval(val level: EarTestLevel, interval: Interval, val lowFromDo: Int) {
    MINOR_SECOND(INTERMEDIATE, Interval.MINOR_SECOND, lowFromDo = -1),
    MAJOR_SECOND(INTERMEDIATE, Interval.MAJOR_SECOND, lowFromDo = 0),
    MINOR_THIRD(BEGINNER, Interval.MINOR_THIRD, lowFromDo = 4),
    MAJOR_THIRD(BEGINNER, Interval.MAJOR_THIRD, lowFromDo = 0),
    PERFECT_FOURTH(BEGINNER, Interval.PERFECT_FOURTH, lowFromDo = -5),
    TRITONE(ADVANCED, Interval.AUGMENTED_FOURTH, lowFromDo = 5),
    PERFECT_FIFTH(BEGINNER, Interval.PERFECT_FIFTH, lowFromDo = 0),
    MINOR_SIXTH(INTERMEDIATE, Interval.MINOR_SIXTH, lowFromDo = 4),
    MAJOR_SIXTH(INTERMEDIATE, Interval.MAJOR_SIXTH, lowFromDo = 0),
    MINOR_SEVENTH(ADVANCED, Interval.MINOR_SEVENTH, lowFromDo = -5),
    MAJOR_SEVENTH(ADVANCED, Interval.MAJOR_SEVENTH, lowFromDo = 0),
    OCTAVE(BEGINNER, Interval.OCTAVE, lowFromDo = 0),
    ;

    val semitones: Int = interval.semitones
}
