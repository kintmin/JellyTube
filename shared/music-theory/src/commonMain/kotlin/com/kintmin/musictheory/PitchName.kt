package com.kintmin.musictheory

import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE

/** 옥타브를 뺀 음 이름. 화음의 근음처럼 높이와 상관없이 부를 때 쓴다. */
data class PitchName(val letter: PitchLetter, val accidental: Int = 0) {

    /** 옥타브를 무시한 건반. 도가 0 이다. */
    val pitchClass: Int get() = aboveC.semitones.mod(SEMITONES_PER_OCTAVE)

    /** 도에서 이 음까지 올라온 거리. */
    val aboveC: Interval get() = Interval(steps = letter.ordinal, semitones = letter.semitones + accidental)

    operator fun plus(interval: Interval): PitchName = (Pitch(letter, octave = 0, accidental) + interval).name

    /** 건반 번호 [midi] 이상에서 가장 낮은 이 이름의 음. */
    fun lowestFrom(midi: Int): Pitch {
        val lowest = Pitch(letter, octave = 0, accidental)
        return lowest.copy(octave = -(lowest.midi - midi).floorDiv(SEMITONES_PER_OCTAVE))
    }

    companion object {
        /** 열두 건반을 흔히 부르는 이름. */
        val COMMON: List<PitchName> = listOf(
            PitchName(PitchLetter.C),
            PitchName(PitchLetter.D, accidental = -1),
            PitchName(PitchLetter.D),
            PitchName(PitchLetter.E, accidental = -1),
            PitchName(PitchLetter.E),
            PitchName(PitchLetter.F),
            PitchName(PitchLetter.F, accidental = 1),
            PitchName(PitchLetter.G),
            PitchName(PitchLetter.A, accidental = -1),
            PitchName(PitchLetter.A),
            PitchName(PitchLetter.B, accidental = -1),
            PitchName(PitchLetter.B),
        )
    }
}
