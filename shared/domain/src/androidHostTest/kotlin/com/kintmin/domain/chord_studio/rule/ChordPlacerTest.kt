package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordPerformance
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordPlacerTest {

    private val melody = MelodyNoteLayer(MelodyInstrument.LEAD, listOf(MelodyNote(startTick = 0, lengthTick = BAR, midi = 72)))
    private val empty = MelodyNoteLayer(MelodyInstrument.SOFT_LEAD)
    private val progression = POSSIBLE_PROGRESSIONS[1]

    private fun perform(pattern: ChordPattern = ChordPattern.BLOCK, song: MelodyScore? = null): ChordPerformance =
        performChords(ChordSample.Linked(progression), pattern, MelodyInstrument.ARPEGGIO, song = song)

    private fun MelodyScore.notesOf(layerIndex: Int): List<MelodyNote> = (layers[layerIndex] as MelodyNoteLayer).notes

    @Test
    fun `재생선이 마디 선에 있든 마디 안에 있든 그 마디의 처음에 붙인다`() = EMPTY_SONGS.forEach { song ->
        MelodyScore.BPM_RANGE.map { song.copy(bpm = it) }.forEach { score ->
            repeat(50) { bar ->
                val barStart = bar * score.ticksPerBar
                listOf(barStart, barStart + BEAT, barStart + score.ticksPerBar - BEAT).forEach { tick ->
                    assertEquals("$score $tick", barStart, chordPlacementAt(score, score.msOf(tick), openedLayerIndex = null).startTick)
                }
            }
        }
    }

    @Test
    fun `연 레이어의 마디가 비어 있으면 거기에 이어 붙이고 있던 음표는 그대로 둔다`() {
        val score = MelodyScore(layers = listOf(empty, melody))
        val chords = perform()

        val placed = chordPlacementAt(score, score.msOf(BAR), openedLayerIndex = 1).place(chords)

        assertEquals(1, placed.layerIndex)
        val (untouched, extended) = placed.performance.score.layers
        assertEquals(listOf(empty, melody.instrument), listOf(untouched, (extended as MelodyNoteLayer).instrument))
        val notes = placed.performance.score.notesOf(1)
        assertEquals(melody.notes, notes - notes.slice(placed.noteIndices).toSet())
        assertEquals(
            (chords.score.layers.single() as MelodyNoteLayer).notes.map { it.copy(startTick = it.startTick + BAR) },
            notes.slice(placed.noteIndices),
        )
    }

    @Test
    fun `화음이 울릴 마디에 음표가 있으면 멜로디와 섞지 않고 새 레이어에 붙인다`() {
        val melodyFromSecondBar = melody.copy(notes = melody.notes.map { it.copy(startTick = BAR) })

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
            performChords(ChordSample.Single(chord), ChordPattern.BLOCK, MelodyInstrument.LEAD, song = MelodyScore())
                .score.layers.single()
        }
        val longMelody = melody.copy(notes = melody.notes.map { it.copy(lengthTick = 2 * BAR) })
        val score = MelodyScore(layers = layers + longMelody)

        val (onFirst, onSecond, onMelody) = score.layers.indices.map { opened ->
            chordPlacementAt(score, score.msOf(BAR), openedLayerIndex = opened)
        }

        assertEquals(listOf(first) to 0, onFirst.preceding to onFirst.layerIndex)
        assertEquals(listOf(second) to 1, onSecond.preceding to onSecond.layerIndex)
        assertTrue("$onMelody", onMelody.preceding.isNotEmpty() && onMelody.layerIndex in layers.indices)
    }

    @Test
    fun `어떤 방식으로 쳐도 끝난 자리에 이어 붙이면 앞의 화음과 겹치지 않는다`() = EMPTY_SONGS.forEach { song ->
        ChordPattern.entries.forEach { pattern ->
            val opened = song.copy(layers = listOf(empty))
            val first = ChordPlacement(opened, layerIndex = 0, startTick = 0).place(perform(pattern, opened))
            val score = first.performance.score

            val second = chordPlacementAt(score, score.msOf(first.endTick), openedLayerIndex = 0).place(perform(pattern, score))

            assertEquals("$pattern", 0, second.layerIndex)
            val (before, after) = second.performance.score.notesOf(0).withIndex().partition { it.index !in second.noteIndices }
            assertTrue("$pattern", before.maxOf { it.value.endTick } <= after.minOf { it.value.startTick })
        }
    }

    @Test
    fun `아무 소리도 없는 곡은 붙이는 화음의 박자를 따르고, 붙이는 마디의 번호는 그대로다`() {
        listOf(MelodyScore(), MelodyScore(layers = listOf(empty))).forEach { song ->
            val placed = chordPlacementAt(song, song.msOf(2 * BAR), openedLayerIndex = null).place(perform(ChordPattern.WALTZ, song))

            val score = placed.performance.score
            assertEquals(ChordPattern.WALTZ.beatsPerBar, score.beatsPerBar)
            assertEquals(2 * score.ticksPerBar, score.notesOf(placed.layerIndex).minOf { it.startTick })
        }
    }

    @Test
    fun `소리가 꺼져 있어도 음표가 있는 곡의 박자는 바꾸지 않는다`() {
        val song = MelodyScore(layers = listOf(melody.copy(isMuted = true)))

        val placed = ChordPlacement(song, layerIndex = null, startTick = 0).place(perform(ChordPattern.WALTZ, song))

        assertEquals(song.beatsPerBar, placed.performance.score.beatsPerBar)
    }

    /** 4박도 3박도 아니게 세는 방식. 어느 곡에서든 마디와 어긋날 수 있다. */
    private val irregular = listOf(
        ChordPattern.SEVEN_EIGHT,
        ChordPattern.TOTAL_SERIALISM,
        ChordPattern.ADDITIVE_PROCESS,
        ChordPattern.SUBTRACTIVE_PROCESS,
    )

    @Test
    fun `제 박자가 없는 방식은 4박 곡과 3박 곡의 마디에 모두 맞춰 치고, 있는 방식은 다른 박자의 곡에서 어긋난다고 한다`() =
        EMPTY_SONGS.forEach { song ->
            val placement = ChordPlacement(song.copy(layers = listOf(melody)), layerIndex = null, startTick = 0)

            (ChordPattern.entries - irregular).forEach { pattern ->
                val isSameMeter = pattern.beatsPerBar == null || pattern.beatsPerBar == song.beatsPerBar
                assertEquals("${song.beatsPerBar} $pattern", isSameMeter, placement.fits(pattern))
            }
            assertFalse("${song.beatsPerBar}", placement.fits(ChordPattern.SEVEN_EIGHT))
        }

    @Test
    fun `아무 소리도 없는 곡에서는 왈츠가 어긋난다고 하지 않는다`() {
        assertTrue(ChordPlacement(MelodyScore(), layerIndex = null, startTick = 0).fits(ChordPattern.WALTZ))
    }

    @Test
    fun `붙인 자리에서 재생하면 울리는 화음을 짚고 그 앞에서는 아무것도 짚지 않는다`() = MelodyScore.BPM_RANGE.forEach { bpm ->
        val placed = ChordPlacement(MelodyScore(bpm), layerIndex = null, startTick = 3 * BAR).place(perform())

        placed.performance.cues.forEach { cue ->
            assertEquals("$bpm $cue", cue.chordIndex, placed.performance.chordIndexAt(placed.performance.score.msOf(cue.startTick)))
        }
        assertNull("$bpm", placed.performance.chordIndexAt(placed.performance.score.msOf(2 * BAR)))
    }
}
