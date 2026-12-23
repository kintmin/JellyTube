package com.kintmin.musictheory

/** 글자 이름까지 정해진 음. 미♭ 과 레♯ 은 건반이 같아도 다른 음이다. [accidental] 은 올림이 양수, 내림이 음수다. */
data class Pitch(val letter: PitchLetter, val octave: Int, val accidental: Int = 0) {

    val name: PitchName get() = PitchName(letter, accidental)

    /** 건반 번호. 가온다(C4)가 60 이다. */
    val midi: Int get() = (octave + 1) * SEMITONES_PER_OCTAVE + letter.semitones + accidental

    operator fun plus(interval: Interval): Pitch {
        val steps = letter.ordinal + interval.steps
        val natural = Pitch(
            letter = PitchLetter.entries[steps.mod(PitchLetter.entries.size)],
            octave = octave + steps.floorDiv(PitchLetter.entries.size),
        )
        return natural.copy(accidental = midi + interval.semitones - natural.midi)
    }

    companion object {
        const val SEMITONES_PER_OCTAVE = 12
    }
}
