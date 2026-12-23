package com.kintmin.musictheory

/** 두 음 사이의 거리. [steps] 는 도에서 레처럼 글자 이름이 넘어간 수, [semitones] 는 건반이 넘어간 수다. */
data class Interval(val steps: Int, val semitones: Int) {

    operator fun plus(other: Interval) = Interval(steps + other.steps, semitones + other.semitones)

    operator fun minus(other: Interval) = Interval(steps - other.steps, semitones - other.semitones)

    companion object {
        val UNISON = Interval(0, 0)
        val AUGMENTED_UNISON = Interval(0, 1)
        val MINOR_SECOND = Interval(1, 1)
        val MAJOR_SECOND = Interval(1, 2)
        val AUGMENTED_SECOND = Interval(1, 3)
        val MINOR_THIRD = Interval(2, 3)
        val MAJOR_THIRD = Interval(2, 4)
        val PERFECT_FOURTH = Interval(3, 5)
        val AUGMENTED_FOURTH = Interval(3, 6)
        val DIMINISHED_FIFTH = Interval(4, 6)
        val PERFECT_FIFTH = Interval(4, 7)
        val AUGMENTED_FIFTH = Interval(4, 8)
        val MINOR_SIXTH = Interval(5, 8)
        val MAJOR_SIXTH = Interval(5, 9)
        val AUGMENTED_SIXTH = Interval(5, 10)
        val DIMINISHED_SEVENTH = Interval(6, 9)
        val MINOR_SEVENTH = Interval(6, 10)
        val MAJOR_SEVENTH = Interval(6, 11)
        val OCTAVE = Interval(7, 12)
        val MINOR_NINTH = OCTAVE + MINOR_SECOND
        val MAJOR_NINTH = OCTAVE + MAJOR_SECOND
        val AUGMENTED_NINTH = OCTAVE + AUGMENTED_SECOND
        val PERFECT_ELEVENTH = OCTAVE + PERFECT_FOURTH
        val AUGMENTED_ELEVENTH = OCTAVE + AUGMENTED_FOURTH
        val MINOR_THIRTEENTH = OCTAVE + MINOR_SIXTH
        val MAJOR_THIRTEENTH = OCTAVE + MAJOR_SIXTH
    }
}
