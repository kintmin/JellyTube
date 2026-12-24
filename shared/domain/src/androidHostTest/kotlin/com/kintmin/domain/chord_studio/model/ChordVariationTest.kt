package com.kintmin.domain.chord_studio.model

import com.kintmin.musictheory.Scale
import org.junit.Assert.assertEquals
import org.junit.Test

class ChordVariationTest {

    private val dorian = ScaleChange(Scale.DORIAN)

    @Test
    fun `화음을 바꾸는 것과 놓는 자리, 치는 방식은 겹치고, 같은 갈래끼리는 나중에 고른 것만 남는다`() {
        val all = ChordVariation() + dorian + ChordVoicing.OPEN + ChordPattern.SWING
        assertEquals(setOf(dorian, ChordVoicing.OPEN, ChordPattern.SWING), all.techniques.toSet())

        val replaced = all + ChordSubstitution.EXTENSION + ChordVoicing.SHELL + ChordPattern.CANON
        assertEquals(setOf(ChordSubstitution.EXTENSION, ChordVoicing.SHELL, ChordPattern.CANON), replaced.techniques.toSet())
    }

    @Test
    fun `하나를 빼도 나머지와 빠르기는 남는다`() {
        val fast = ChordVariation(tempo = ChordTempo.FAST)
        val all = listOf(dorian, ChordVoicing.OPEN, ChordPattern.SWING)
        fun with(techniques: List<ChordTechnique>) = techniques.fold(fast) { variation, technique -> variation + technique }

        all.forEach { removed -> assertEquals(with(all - removed), with(all) - removed) }
    }
}
