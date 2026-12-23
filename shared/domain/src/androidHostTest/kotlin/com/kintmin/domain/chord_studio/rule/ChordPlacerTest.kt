package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordPerformance
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.domain.melody_studio.model.MelodyScore.Companion.TICKS_PER_BAR
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordPlacerTest {

    private val melody = MelodyNoteLayer(MelodyInstrument.LEAD, listOf(MelodyNote(startTick = 0, lengthTick = TICKS_PER_BAR, midi = 72)))
    private val empty = MelodyNoteLayer(MelodyInstrument.SOFT_LEAD)
    private val progression = POSSIBLE_PROGRESSIONS[1]

    private fun perform(pattern: ChordPattern = ChordPattern.BLOCK): ChordPerformance =
        performChords(ChordSample.Linked(progression), pattern, MelodyInstrument.ARPEGGIO)

    private fun MelodyScore.notesOf(layerIndex: Int): List<MelodyNote> = (layers[layerIndex] as MelodyNoteLayer).notes

    @Test
    fun `재생선이 마디 선에 있든 마디 안에 있든 그 마디의 처음에 붙인다`() = MelodyScore.BPM_RANGE.forEach { bpm ->
        val score = MelodyScore(bpm)
        repeat(50) { bar ->
            val barStart = bar * TICKS_PER_BAR
            listOf(barStart, barStart + BEAT, barStart + TICKS_PER_BAR - BEAT).forEach { tick ->
                assertEquals("$bpm $tick", barStart, chordPlacementAt(score, score.msOf(tick), openedLayerIndex = null).startTick)
            }
        }
    }

    @Test
    fun `연 레이어의 마디가 비어 있으면 거기에 이어 붙이고 있던 음표는 그대로 둔다`() {
        val score = MelodyScore(layers = listOf(empty, melody))
        val chords = perform()

        val placed = chordPlacementAt(score, score.msOf(TICKS_PER_BAR), openedLayerIndex = 1).place(chords)

        assertEquals(1, placed.layerIndex)
        val (untouched, extended) = placed.performance.score.layers
        assertEquals(listOf(empty, melody.instrument), listOf(untouched, (extended as MelodyNoteLayer).instrument))
        val notes = placed.performance.score.notesOf(1)
        assertEquals(melody.notes, notes - notes.slice(placed.noteIndices).toSet())
        assertEquals(
            (chords.score.layers.single() as MelodyNoteLayer).notes.map { it.copy(startTick = it.startTick + TICKS_PER_BAR) },
            notes.slice(placed.noteIndices),
        )
    }

    @Test
    fun `화음이 울릴 마디에 음표가 있으면 멜로디와 섞지 않고 새 레이어에 붙인다`() {
        val melodyFromSecondBar = melody.copy(notes = melody.notes.map { it.copy(startTick = TICKS_PER_BAR) })

        listOf(melody, melodyFromSecondBar).forEach { layer ->
            val score = MelodyScore(layers = listOf(layer))
            val placed = chordPlacementAt(score, positionMs = 0, openedLayerIndex = 0).place(perform())

            assertEquals(layer, placed.performance.score.layers[0])
            assertEquals(1, placed.layerIndex)
            assertEquals(placed.performance.score.notesOf(1).indices, placed.noteIndices)
        }
    }

    @Test
    fun `드럼이거나 소리가 꺼진 레이어에는 이어 붙이지 않는다`() {
        val unfit = listOf(MelodyNoteLayer(MelodyInstrument.DRUMS), empty.copy(isMuted = true), empty.copy(volume = 0f))

        unfit.forEach { layer ->
            assertNull("$layer", chordPlacementAt(MelodyScore(layers = listOf(layer)), positionMs = 0, openedLayerIndex = 0).layerIndex)
        }
    }

    @Test
    fun `앞 화음은 연 레이어에서 찾고, 없으면 화음이 있는 레이어에서 찾아 거기에 이어 붙인다`() {
        val (first, second) = POSSIBLE_PROGRESSIONS.map { it.chords.first() }
        val layers = listOf(first, second).map { chord ->
            performChords(ChordSample.Single(chord), ChordPattern.BLOCK, MelodyInstrument.LEAD, holdTick = TICKS_PER_BAR)
                .score.layers.single()
        }
        val longMelody = melody.copy(notes = melody.notes.map { it.copy(lengthTick = 2 * TICKS_PER_BAR) })
        val score = MelodyScore(layers = layers + longMelody)

        val (onFirst, onSecond, onMelody) = score.layers.indices.map { opened ->
            chordPlacementAt(score, score.msOf(TICKS_PER_BAR), openedLayerIndex = opened)
        }

        assertEquals(listOf(first) to 0, onFirst.preceding to onFirst.layerIndex)
        assertEquals(listOf(second) to 1, onSecond.preceding to onSecond.layerIndex)
        assertTrue("$onMelody", onMelody.preceding.isNotEmpty() && onMelody.layerIndex in layers.indices)
    }

    @Test
    fun `어떤 방식으로 쳐도 끝난 자리에 이어 붙이면 앞의 화음과 겹치지 않는다`() = ChordPattern.entries.forEach { pattern ->
        val first = ChordPlacement(MelodyScore(layers = listOf(empty)), layerIndex = 0, startTick = 0).place(perform(pattern))
        val score = first.performance.score

        val second = chordPlacementAt(score, score.msOf(first.endTick), openedLayerIndex = 0).place(perform(pattern))

        assertEquals("$pattern", 0, second.layerIndex)
        val (before, after) = second.performance.score.notesOf(0).withIndex().partition { it.index !in second.noteIndices }
        assertTrue("$pattern", before.maxOf { it.value.endTick } <= after.minOf { it.value.startTick })
    }

    @Test
    fun `붙인 자리에서 재생하면 울리는 화음을 짚고 그 앞에서는 아무것도 짚지 않는다`() = MelodyScore.BPM_RANGE.forEach { bpm ->
        val placed = ChordPlacement(MelodyScore(bpm), layerIndex = null, startTick = 3 * TICKS_PER_BAR).place(perform())

        placed.performance.cues.forEach { cue ->
            assertEquals("$bpm $cue", cue.chordIndex, placed.performance.chordIndexAt(placed.performance.score.msOf(cue.startTick)))
        }
        assertNull("$bpm", placed.performance.chordIndexAt(placed.performance.score.msOf(2 * TICKS_PER_BAR)))
    }
}
