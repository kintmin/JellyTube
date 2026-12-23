package com.kintmin.musictheory

import kotlin.test.Test
import kotlin.test.assertEquals

class PitchTest {

    private val middleC = Pitch(PitchLetter.C, 4)

    @Test
    fun `옥타브 숫자는 도에서 바뀐다`() {
        assertEquals(60, middleC.midi)
        assertEquals(59, Pitch(PitchLetter.B, 3).midi)
        assertEquals(69, Pitch(PitchLetter.A, 4).midi)
    }

    @Test
    fun `건반이 같아도 음정에 맞는 글자로 적는다`() {
        val sharpNinth = middleC + Interval.AUGMENTED_NINTH
        val minorTenth = middleC + Interval.OCTAVE + Interval.MINOR_THIRD

        assertEquals(Pitch(PitchLetter.D, 5, accidental = 1), sharpNinth)
        assertEquals(Pitch(PitchLetter.E, 5, accidental = -1), minorTenth)
        assertEquals(sharpNinth.midi, minorTenth.midi)
    }

    @Test
    fun `시에서 올라가면 다음 옥타브로 넘어간다`() {
        assertEquals(Pitch(PitchLetter.C, 4, accidental = 1), Pitch(PitchLetter.B, 3) + Interval.MAJOR_SECOND)
    }
}
