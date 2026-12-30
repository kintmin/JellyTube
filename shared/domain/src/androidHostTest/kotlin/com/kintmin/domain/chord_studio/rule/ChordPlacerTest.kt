package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordPerformance
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordSection
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordPlacerTest {

    private val melody = MelodyNoteLayer(MelodyInstrument.LEAD, listOf(MelodyNote(startTick = 0, lengthTick = BAR, midi = 72)))
    private val empty = MelodyNoteLayer(MelodyInstrument.SOFT_LEAD)
    private val emptyBass = MelodyNoteLayer(MelodyInstrument.BASS)

    /** 첫 마디에서 화음을 친 레이어. */
    private val chordLayer = MelodyNoteLayer(MelodyInstrument.SOFT_LEAD, C_MAJOR.map { MelodyNote(0, BAR, it) })
    private val progression = POSSIBLE_PROGRESSIONS[1]

    private fun perform(pattern: ChordPattern = ChordPattern.BLOCK, song: MelodyScore? = null): ChordPerformance =
        performChords(ChordSample.Linked(progression), pattern, MelodyInstrument.ARPEGGIO, placement = song?.atStart())

    /** 가락까지 얹어 친 것. */
    private fun performWithTune(song: MelodyScore? = null, pattern: ChordPattern = ChordPattern.BLOCK): ChordPerformance {
        val sample = ChordSample.Varied(progression, ChordVariation(pattern = pattern))
        val tune = recommendTunes(sample, song?.atStart(), feeling = null, count = 1).first()
        return performChords(sample.copy(tune = tune), ChordPattern.BLOCK, MelodyInstrument.ARPEGGIO, placement = song?.atStart())
    }

    private fun MelodyScore.notesOf(layerIndex: Int): List<MelodyNote> = (layers[layerIndex] as MelodyNoteLayer).notes

    private fun List<MelodyNote>.movedBy(ticks: Int) = map { it.copy(startTick = it.startTick + ticks) }

    private fun MelodyScore.notesOf(section: ChordSection): List<List<MelodyNote>> = section.parts.map { part ->
        noteIndicesOf(section, part).map(notesOf(checkNotNull(part.layerIndex))::get)
    }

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
        assertEquals(chords.score.notesOf(0).movedBy(BAR), notes.slice(placed.noteIndices))
    }

    @Test
    fun `함께 얹은 가락은 멜로디를 부르던 레이어에 이어 붙이고, 그 레이어를 열어 두었어도 화음은 거기에 섞지 않는다`() {
        val chords = performWithTune()

        listOf(listOf(melody), listOf(melody, chordLayer)).forEach { layers ->
            listOf(null, 0).forEach { opened ->
                val song = MelodyScore(layers = layers)
                val placed = chordPlacementAt(song, song.msOf(BAR), openedLayerIndex = opened).place(chords)
                val score = placed.performance.score

                assertEquals("$opened", melody.copy(notes = melody.notes + chords.score.notesOf(2).movedBy(BAR)), score.layers[0])
                assertEquals("$opened", 1, placed.layerIndex)
                assertEquals("$opened", chords.score.notesOf(0).movedBy(BAR), score.notesOf(1).slice(placed.noteIndices))
                assertEquals("$opened", 3, score.layers.size)
            }
        }
    }

    @Test
    fun `이어서 붙이면 화음과 베이스, 가락이 저마다 제 레이어에서 이어진다`() {
        val song = MelodyScore()
        val first = chordPlacementAt(song, positionMs = 0, openedLayerIndex = null).place(performWithTune(song))
        val score = first.performance.score

        val second = chordPlacementAt(score, score.msOf(first.endTick), first.layerIndex).place(performWithTune(song)).performance.score

        val expected = score.layers.indices.map { score.notesOf(it) + score.notesOf(it).movedBy(first.endTick) }
        assertEquals(expected, second.layers.indices.map { second.notesOf(it) })
    }

    @Test
    fun `앞서 얹은 가락이 많이 뛰어다니거나 더 높은 멜로디가 있어도 다음 가락은 거기에, 화음은 앞 화음에 이어 붙인다`() {
        val first = chordPlacementAt(MelodyScore(), positionMs = 0, openedLayerIndex = null).place(performWithTune())
        val score = first.performance.score
        val tune = score.layers.last() as MelodyNoteLayer
        val leaping = tune.copy(notes = tune.notes.mapIndexed { index, note -> note.copy(midi = if (index % 2 == 0) 67 else 79) })
        val higherMelody = melody.copy(notes = melody.notes.map { it.copy(midi = 88) })

        listOf(leaping to emptyList(), leaping to listOf(higherMelody), tune to listOf(higherMelody)).forEach { (sung, others) ->
            val song = score.copy(layers = score.layers - tune + sung + others)
            val chords = performWithTune()
            val expected = score.layers.indices.map { song.notesOf(it) + chords.score.notesOf(it).movedBy(first.endTick) }

            listOf(null, score.layers.lastIndex).forEach { opened ->
                val placed = chordPlacementAt(song, song.msOf(first.endTick), opened).place(chords).performance.score
                assertEquals("$opened $others", expected, score.layers.indices.map { placed.notesOf(it) })
            }
        }
    }

    @Test
    fun `어떤 방식으로 쳐서 보내거나 이어 붙여도 담아 둔 흐름의 부분마다 제 음표를 빠짐없이 가리킨다`() = EMPTY_SONGS.forEach { song ->
        ChordPattern.entries.forEach { pattern ->
            listOf(performWithTune(pattern = pattern).score, performWithTune(song, pattern).score).forEach { sent ->
                assertEquals("$pattern", sent.layers.indices.map { sent.notesOf(it) }, sent.notesOf(sent.chordSections.single()))
            }

            val chords = performWithTune(song, pattern)
            val first = chordPlacementAt(song, positionMs = 0, openedLayerIndex = null).place(chords)
            val score = first.performance.score
            val second = chordPlacementAt(score, score.msOf(first.endTick), openedLayerIndex = null).place(chords).performance.score

            val played = chords.score.layers.indices.map { chords.score.notesOf(it) }
            val expected = listOf(played, played.map { it.movedBy(first.endTick) })
            assertEquals("$pattern", expected, second.chordSections.map { second.notesOf(it) })
        }
    }

    @Test
    fun `가락을 이어 부를 레이어가 없으면 알아듣지 못한 화음에도 섞지 않고 새 레이어에 붙인다`() {
        val busyMelody = melody.copy(notes = melody.notes.map { it.copy(startTick = 2 * BAR) })
        val chords = performWithTune()

        listOf(chordLayer, busyMelody, emptyBass, empty).forEach { layer ->
            val song = MelodyScore(layers = listOf(layer))
            val placed = chordPlacementAt(song, song.msOf(2 * BAR), openedLayerIndex = null).place(chords).performance.score

            val tune = chords.score.layers.last() as MelodyNoteLayer
            assertEquals("$layer", tune.copy(notes = tune.notes.movedBy(2 * BAR)), placed.layers.last())
        }
    }

    @Test
    fun `베이스를 이어 붙일 레이어가 있으면 붙이기 전에도 그 레이어의 소리로 들려준다`() {
        val basses = listOf(MelodyInstrument.BASS, MelodyInstrument.BASS_GUITAR)
        basses.flatMap { old -> listOf(old to MelodyInstrument.PIANO, old to MelodyInstrument.LEAD) }.forEach { (old, chords) ->
            val placement =
                chordPlacementAt(MelodyScore(layers = listOf(melody, MelodyNoteLayer(old))), positionMs = 0, openedLayerIndex = 0)
            val heard = performChords(ChordSample.Linked(progression), ChordPattern.BLOCK, chords, placement = placement).score.layers[1] as MelodyNoteLayer

            assertEquals("$chords", old, heard.instrument)
        }
    }

    @Test
    fun `화음의 베이스는 나머지와 섞지 않고, 그 마디가 빈 베이스 레이어가 있으면 거기에 없으면 새 레이어에 붙인다`() {
        val chords = perform()
        val busyBass = emptyBass.copy(notes = listOf(MelodyNote(startTick = 0, lengthTick = BAR, midi = 40)))
        val emptyBassGuitar = MelodyNoteLayer(MelodyInstrument.BASS_GUITAR)
        val bassIndices = listOf(
            listOf(melody) to 2,
            listOf(melody, emptyBass) to 1,
            listOf(melody, busyBass) to 3,
            listOf(melody, busyBass, emptyBass) to 2,
            listOf(melody, emptyBassGuitar) to 1,
            listOf(melody, busyBass.copy(instrument = MelodyInstrument.BASS_GUITAR)) to 3,
        )

        bassIndices.forEach { (layers, expected) ->
            val placed = chordPlacementAt(MelodyScore(layers = layers), positionMs = 0, openedLayerIndex = 0).place(chords)
            val score = placed.performance.score

            val instrument = (layers.getOrNull(expected) ?: emptyBass).instrument
            assertEquals("$expected", instrument, (score.layers[expected] as MelodyNoteLayer).instrument)
            assertEquals("$expected", chords.score.notesOf(1), score.notesOf(expected))
            assertEquals("$expected", chords.score.notesOf(0), score.notesOf(checkNotNull(placed.layerIndex)))
            val untouched = layers.indices - expected
            assertEquals("$expected", untouched.map(layers::get), untouched.map(score.layers::get))
        }
    }

    @Test
    fun `새 레이어는 들은 악기와 음표, 크기 그대로 붙고, 빈 레이어에 붙여도 크기는 같다`() {
        val chords = performChords(ChordSample.Linked(progression), ChordPattern.BLOCK, empty.instrument)
        val (onNew, onEmpty) = listOf(melody, empty).map {
            chordPlacementAt(MelodyScore(layers = listOf(it)), positionMs = 0, openedLayerIndex = 0).place(chords).performance.score.layers
        }

        assertEquals(chords.score.layers, onNew - melody)
        assertEquals(chords.score.layers, onEmpty)
    }

    @Test
    fun `베이스 레이어를 열어 두고 붙이면 거기에는 화음의 베이스만 들어간다`() {
        val chords = perform()
        val placed = chordPlacementAt(MelodyScore(layers = listOf(emptyBass)), positionMs = 0, openedLayerIndex = 0).place(chords)

        assertEquals(chords.score.notesOf(1), placed.performance.score.notesOf(0))
        assertEquals(chords.score.notesOf(0), placed.performance.score.notesOf(checkNotNull(placed.layerIndex)))
    }

    @Test
    fun `레이어가 몇 개까지 느는지 미리 알려 준 만큼만 는다`() {
        val songs = listOf(
            emptyList(), listOf(melody), listOf(empty), listOf(emptyBass), listOf(empty, emptyBass), listOf(melody, emptyBass),
        )

        songs.forEach { layers ->
            val placement = chordPlacementAt(MelodyScore(layers = layers), positionMs = 0, openedLayerIndex = layers.indices.firstOrNull())
            assertEquals("$layers", placement.layerCountAfter, placement.place(perform()).performance.score.layers.size)
        }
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
        val unfit = listOf(MelodyNoteLayer(MelodyInstrument.DRUMS)) +
            listOf(empty, emptyBass).flatMap { listOf(it.copy(isMuted = true), it.copy(volume = 0f)) }

        unfit.forEach { layer ->
            val placement = chordPlacementAt(MelodyScore(layers = listOf(layer)), positionMs = 0, openedLayerIndex = 0)
            assertEquals("$layer", listOf(null, null), listOf(placement.layerIndex, placement.bassLayerIndex))
        }
    }

    @Test
    fun `앞 화음은 연 레이어에서 찾고, 없으면 화음이 있는 레이어에서 찾아 거기에 이어 붙인다`() {
        val (first, second) = POSSIBLE_PROGRESSIONS.map { it.chords.first() }.distinct()
        val layers = listOf(first, second).map { chord ->
            MelodyNoteLayer(MelodyInstrument.LEAD, chord.shapeKeys.map { MelodyNote(0, BAR, it) })
        }
        val longMelody = melody.copy(notes = melody.notes.map { it.copy(lengthTick = 2 * BAR) })
        val bassLine = emptyBass.copy(notes = List(8) { MelodyNote(it * EIGHTH, EIGHTH, if (it % 2 == 0) 36 else 43) })
        val score = MelodyScore(layers = layers + longMelody + bassLine)

        val (onFirst, onSecond, onMelody, onBass) = score.layers.indices.map { opened ->
            chordPlacementAt(score, score.msOf(BAR), openedLayerIndex = opened)
        }

        assertEquals(listOf(first) to 0, onFirst.preceding to onFirst.layerIndex)
        assertEquals(listOf(second) to 1, onSecond.preceding to onSecond.layerIndex)
        listOf(onMelody, onBass).forEach { assertTrue("$it", it.preceding.isNotEmpty() && it.layerIndex in layers.indices) }
    }

    @Test
    fun `어떤 방식으로 쳐도 끝난 자리에 이어 붙이면 앞의 화음과 겹치지 않는다`() = EMPTY_SONGS.forEach { song ->
        ChordPattern.entries.forEach { pattern ->
            val opened = song.copy(layers = listOf(empty))
            val first = ChordPlacement(opened, layerIndex = 0, startTick = 0).place(perform(pattern, opened))
            val score = first.performance.score

            val second = chordPlacementAt(score, score.msOf(first.endTick), openedLayerIndex = 0).place(perform(pattern, score))

            assertEquals("$pattern", 0, second.layerIndex)
            assertEquals("$pattern", score.layers.size, second.performance.score.layers.size)
            score.layers.indices.forEach { index ->
                val notes = second.performance.score.notesOf(index)
                val before = score.notesOf(index)
                assertEquals("$pattern", before, notes.take(before.size))
                assertTrue("$pattern", before.maxOf { it.endTick } <= notes.drop(before.size).minOf { it.startTick })
            }
        }
    }

    @Test
    fun `아무 소리도 없는 곡은 붙이는 화음의 박자를 따르고, 붙이는 마디의 번호는 그대로다`() {
        listOf(MelodyScore(), MelodyScore(layers = listOf(empty))).forEach { song ->
            val placed = chordPlacementAt(song, song.msOf(2 * BAR), openedLayerIndex = null).place(perform(ChordPattern.WALTZ, song))

            val score = placed.performance.score
            assertEquals(ChordPattern.WALTZ.beatsPerBar, score.beatsPerBar)
            val notes = score.layers.flatMap { (it as MelodyNoteLayer).notes }
            assertEquals(2 * score.ticksPerBar, notes.minOf { it.startTick })
        }
    }

    @Test
    fun `소리가 꺼져 있어도 음표가 있는 곡의 박자는 바꾸지 않는다`() {
        val song = MelodyScore(layers = listOf(melody.copy(isMuted = true)))

        val placed = ChordPlacement(song, layerIndex = null, startTick = 0).place(perform(ChordPattern.WALTZ, song))

        assertEquals(song.beatsPerBar, placed.performance.score.beatsPerBar)
    }

    /** 몇으로도 세지 않는 방식. 어느 곡에서든 마디와 어긋날 수 있다. */
    private val irregular = listOf(
        ChordPattern.TOTAL_SERIALISM,
        ChordPattern.ADDITIVE_PROCESS,
        ChordPattern.SUBTRACTIVE_PROCESS,
    )

    @Test
    fun `제 박자가 없는 방식은 어느 박자의 곡에서든 마디에 맞춰 치고, 있는 방식은 다른 박자의 곡에서 어긋난다고 한다`() =
        EMPTY_SONGS.forEach { song ->
            val placement = ChordPlacement(song.copy(layers = listOf(melody)), layerIndex = null, startTick = 0)

            (ChordPattern.entries - irregular).forEach { pattern ->
                val isSameMeter = pattern.beatsPerBar == null || pattern.beatsPerBar == song.beatsPerBar
                assertEquals("${song.beatsPerBar} $pattern", isSameMeter, placement.fits(pattern))
            }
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
