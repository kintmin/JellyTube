package com.kintmin.domain.chord_studio.model

import com.kintmin.musictheory.Scale
import org.junit.Assert.assertEquals
import org.junit.Test

class ChordVariationTest {

    private val dorian = ScaleChange(Scale.DORIAN)

    @Test
    fun `화음을 바꾸는 것과 치는 방식은 겹치고, 같은 갈래끼리는 나중에 고른 것만 남는다`() {
        val both = ChordVariation() + dorian + ChordPattern.SWING
        assertEquals(setOf(dorian, ChordPattern.SWING), both.techniques.toSet())

        val replaced = both + ChordSubstitution.EXTENSION + ChordPattern.CANON
        assertEquals(setOf(ChordSubstitution.EXTENSION, ChordPattern.CANON), replaced.techniques.toSet())
    }

    @Test
    fun `하나를 빼도 다른 하나와 빠르기는 남는다`() {
        val both = ChordVariation(tempo = ChordTempo.FAST) + dorian + ChordPattern.SWING

        assertEquals(ChordVariation(change = dorian, tempo = ChordTempo.FAST), both - ChordPattern.SWING)
        assertEquals(ChordVariation(pattern = ChordPattern.SWING, tempo = ChordTempo.FAST), both - dorian)
    }
}
