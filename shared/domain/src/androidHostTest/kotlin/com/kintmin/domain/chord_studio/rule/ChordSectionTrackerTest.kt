package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPart
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordRole
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordSection
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import org.junit.Assert.assertEquals
import org.junit.Test

class ChordSectionTrackerTest {

    private val melody = MelodyNoteLayer(MelodyInstrument.LEAD, listOf(MelodyNote(startTick = 0, lengthTick = BAR, midi = 72)))

    /** 찍어 둔 멜로디 뒤에 화음과 베이스, 가락을 두 번 이어 붙인 곡. 가락은 찍은 멜로디와 한 레이어에 있다. */
    private val song: MelodyScore = (1..2).fold(MelodyScore(layers = listOf(melody)) to BAR) { (score, tick), _ ->
        val placement = chordPlacementAt(score, score.msOf(tick), openedLayerIndex = null)
        val sample = ChordSample.Varied(POSSIBLE_PROGRESSIONS[1], ChordVariation(pattern = ChordPattern.UP_AND_DOWN))
        val tune = recommendTunes(sample, placement, feeling = null, count = 1).first()
        val chords = performChords(sample.copy(tune = tune), ChordPattern.BLOCK, MelodyInstrument.SOFT_LEAD, placement = placement)
        placement.place(chords).let { it.performance.score to it.endTick }
    }.first

    private fun MelodyScore.notesOf(section: ChordSection): Map<ChordRole, List<MelodyNote>> = section.parts
        .filter { it.layerIndex != null }
        .associate { part ->
            part.role to noteIndicesOf(section, part).map((layers[checkNotNull(part.layerIndex)] as MelodyNoteLayer).notes::get)
        }

    /** [part] 의 음표를 하나씩 고친 악보. null 로 바꾼 음표는 지운다. */
    private fun MelodyScore.editing(section: ChordSection, part: ChordPart, edit: (order: Int, MelodyNote) -> MelodyNote?): MelodyScore {
        val indices = noteIndicesOf(section, part)
        val layer = layers[checkNotNull(part.layerIndex)] as MelodyNoteLayer
        val notes = layer.notes.mapIndexedNotNull { index, note ->
            if (index in indices) edit(indices.indexOf(index), note) else note
        }
        return copy(layers = layers.map { if (it === layer) layer.copy(notes = notes) else it }).trackingChordsFrom(this)
    }

    private fun forEachPart(check: (ChordSection, ChordPart) -> Unit) =
        song.chordSections.forEach { section -> section.parts.forEach { check(section, it) } }

    @Test
    fun `레이어를 지워도 흐름의 나머지 부분은 제 음표를 계속 가리킨다`() {
        song.layers.indices.forEach { index ->
            val left = song.withoutLayer(index)

            assertEquals("$index", song.chordSections.size, left.chordSections.size)
            song.chordSections.zip(left.chordSections) { before, after ->
                val expected = song.notesOf(before).filterKeys { before.layerIndexOf(it) != index }
                assertEquals("$index", expected, left.notesOf(after))
            }
        }
    }

    @Test
    fun `음표가 하나라도 남은 흐름은 남고, 모두 지운 흐름만 사라진다`() {
        val (first, second) = song.chordSections
        val oneNoteLeft = first.parts.foldIndexed(song) { index, score, part ->
            score.editing(first, part) { order, note -> note.takeIf { index == 0 && order == 0 } }
        }

        assertEquals(listOf(first, second).map { it.startTick }, oneNoteLeft.chordSections.map { it.startTick })
        assertEquals(listOf(second), oneNoteLeft.editing(first, first.parts[0]) { _, _ -> null }.chordSections)
        assertEquals(emptyList<ChordSection>(), song.layers.fold(song) { score, _ -> score.withoutLayer(0) }.chordSections)
    }

    @Test
    fun `한 부분의 음표를 모두 같은 만큼 옮기면 흐름의 그 부분도 따라간다`() = forEachPart { section, part ->
        val moved = song.editing(section, part) { _, note -> note.copy(startTick = note.startTick + BEAT) }

        val expected = section.copy(parts = section.parts.map { if (it == part) it.copy(startTick = it.startTick + BEAT) else it })
        assertEquals("$part", song.chordSections.map { if (it == section) expected else it }, moved.chordSections)
    }

    @Test
    fun `일부만 옮기거나 음높이와 길이만 바꾸면 흐름은 그 자리에 있다`() = forEachPart { section, part ->
        val (onlyFirst, allButFirst) = listOf(true, false).map { movesFirst ->
            song.editing(section, part) { order, note ->
                if ((order == 0) == movesFirst) note.copy(startTick = note.startTick + EIGHTH) else note
            }
        }
        val reshaped = song.editing(section, part) { _, note -> note.copy(midi = note.midi + 1, lengthTick = note.lengthTick / 2) }

        listOf(onlyFirst, allButFirst, reshaped).forEach { assertEquals("$part", song.chordSections, it.chordSections) }
    }

    @Test
    fun `뒤 흐름의 음표를 앞 흐름이 울리는 데까지 당겨 와도 앞 흐름의 것으로 세지 않는다`() {
        val (first, second) = song.chordSections
        second.parts.forEach { part ->
            val pulled = song.editing(second, part) { _, note -> note.copy(startTick = note.startTick - BEAT) }

            val expected = song.notesOf(first).getValue(part.role).filter { it.startTick < part.startTick - BEAT }
            assertEquals("$part", expected, pulled.notesOf(pulled.chordSections.first()).getValue(part.role))
        }
    }
}
