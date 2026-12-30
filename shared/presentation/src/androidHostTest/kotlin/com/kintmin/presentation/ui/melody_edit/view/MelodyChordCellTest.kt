package com.kintmin.presentation.ui.melody_edit.view

import com.kintmin.domain.chord_studio.model.ChordCue
import com.kintmin.domain.chord_studio.model.ChordPart
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordRole
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordSection
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.domain.chord_studio.rule.performChords
import com.kintmin.domain.chord_studio.rule.progression
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import org.junit.Assert.assertEquals
import org.junit.Test

class MelodyChordCellTest {

    private val chords = ChordSample.Linked(SongTheme.RAINY_WINDOW.flows.first().progression)
    private val score = performChords(chords, ChordPattern.BLOCK, MelodyInstrument.LEAD).score
    private val half = score.ticksPerBar / 2

    /** [cues] 는 반 마디씩 늘어선 화음의 순번이다. */
    private fun sectionAt(startTick: Int, vararg cues: Int): ChordSection = score.chordSections.single().copy(
        cues = cues.mapIndexed { index, chordIndex -> ChordCue(index * half, chordIndex) },
        lengthTick = cues.size * half,
        parts = listOf(ChordPart(ChordRole.CHORDS, layerIndex = 0, startTick = startTick)),
    )

    private fun cellsOf(vararg sections: ChordSection) = score.copy(chordSections = sections.toList()).chordCells()

    private fun cell(section: Int, link: Int, halves: IntRange) =
        MelodyChordCell(section, link, halves.first * half, halves.last * half)

    @Test
    fun `화음은 다음 화음까지 한 칸이고, 잇달아 다시 짚어도 나뉘지 않는다`() {
        assertEquals(
            listOf(cell(section = 0, link = 0, 1..3), cell(section = 0, link = 1, 3..4), cell(section = 0, link = 0, 4..5)),
            cellsOf(sectionAt(half, 0, 0, 1, 0)),
        )
    }

    @Test
    fun `두 흐름이 겹친 데는 나중에 시작한 흐름의 화음만 보이고 나머지는 그대로 보인다`() {
        val long = sectionAt(0, 0, 0, 1, 1, 2, 2, 3, 3)
        val short = sectionAt(3 * half, 0, 0, 1, 1)
        val shown = setOf(
            cell(section = 0, link = 0, 0..2),
            cell(section = 0, link = 1, 2..3),
            cell(section = 1, link = 0, 3..5),
            cell(section = 1, link = 1, 5..7),
            cell(section = 0, link = 3, 7..8),
        )
        assertEquals(shown, cellsOf(long, short).toSet())
    }
}
