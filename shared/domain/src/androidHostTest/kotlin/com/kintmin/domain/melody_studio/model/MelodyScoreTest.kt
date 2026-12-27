package com.kintmin.domain.melody_studio.model

import org.junit.Assert.assertEquals
import org.junit.Test

class MelodyScoreTest {

    private val beat = MelodyNote.TICKS_PER_BEAT

    @Test
    fun `한 마디는 어느 박자에서든 그 이름만큼의 박이다`() = MelodyScore.BEATS_PER_BAR_OPTIONS.forEach { beatsPerBar ->
        val score = MelodyScore(beatsPerBar = beatsPerBar)

        assertEquals(beatsPerBar.toDouble(), score.beatsIn(score.ticksPerBar), 0.0)
    }

    @Test
    fun `8분의 7박을 4분음표 칸으로 나누면 마디마다 처음부터 세고 마지막 칸만 짧다`() {
        val score = MelodyScore(beatsPerBar = 7)
        val bar = 7 * beat / 2
        val cells = generateSequence(score.gridCellAt(bar, beat)) { score.gridCellAt(it.last + 1, beat) }.take(5).toList()

        assertEquals(listOf(0, beat, 2 * beat, 3 * beat, bar), cells.map { it.first - bar })
        assertEquals(cells.drop(1).map { it.first }, cells.dropLast(1).map { it.last + 1 })
    }

    @Test
    fun `나누어떨어지는 박자에서는 곡의 처음부터 센 칸과 같다`() = listOf(3, 4, 5).forEach { beatsPerBar ->
        val score = MelodyScore(beatsPerBar = beatsPerBar)

        (0..3 * score.ticksPerBar step beat / 8).forEach { tick ->
            assertEquals("$beatsPerBar $tick", tick / beat * beat until (tick / beat + 1) * beat, score.gridCellAt(tick, beat))
        }
    }
}
