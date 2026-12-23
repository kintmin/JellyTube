package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore.Companion.TICKS_PER_BAR
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.ChordStack
import com.kintmin.musictheory.PitchLetter
import com.kintmin.musictheory.PitchName
import org.junit.Assert.assertEquals
import org.junit.Test

class ChordReaderTest {

    private val c = Chord(PitchName(PitchLetter.C), ChordKind.MAJOR)
    private val f = Chord(PitchName(PitchLetter.F), ChordKind.MAJOR)
    private val g = Chord(PitchName(PitchLetter.G), ChordKind.DOMINANT_7)

    private fun play(sample: ChordSample, pattern: ChordPattern = ChordPattern.BLOCK): List<MelodyNote> =
        performChords(sample, pattern, MelodyInstrument.LEAD, holdTick = TICKS_PER_BAR)
            .score.layers.filterIsInstance<MelodyNoteLayer>().single().notes

    private fun List<MelodyNote>.fromBar(bar: Int) = map { it.copy(startTick = it.startTick + bar * TICKS_PER_BAR) }

    /** 마지막 음이 끝나는 마디의 다음 마디에서 알아들은 앞 화음. */
    private fun read(notes: List<MelodyNote>): List<Chord> {
        val nextBar = (notes.maxOf { it.endTick } + TICKS_PER_BAR - 1) / TICKS_PER_BAR
        return MelodyNoteLayer(MelodyInstrument.LEAD, notes).chordsBefore(nextBar * TICKS_PER_BAR)
    }

    private fun assertReadsWhatWasPlayed(kinds: List<ChordKind>, patterns: List<ChordPattern>) = kinds.forEach { kind ->
        PitchName.COMMON.map { Chord(it, kind).simplest }.forEach { chord ->
            patterns.forEach { pattern -> assertEquals("$pattern", listOf(chord), read(play(ChordSample.Single(chord), pattern))) }
        }
    }

    @Test
    fun `한 마디나 두 마디에 치는 화음은 어떤 종류를 어느 음에서 쳐도 알아듣는다`() =
        assertReadsWhatWasPlayed(ChordKind.entries, ChordPattern.FAITHFUL - ChordPattern.WALTZ)

    @Test
    fun `왈츠처럼 마디 중간에 끝나 마지막 마디에 베이스가 없어도 알아듣는다`() =
        assertReadsWhatWasPlayed(ChordKind.entries.filter { it.stack == ChordStack.THIRDS }, listOf(ChordPattern.WALTZ))

    @Test
    fun `이어 붙인 화음은 울린 순서로 알아듣고 되풀이한 것은 하나로 친다`() {
        assertEquals(listOf(c, f, g, c), read(play(ChordSample.Linked(progressionOf(listOf(c, c, f, g, c))))))
    }

    @Test
    fun `한 음씩 부르는 멜로디는 화음의 음으로만 되어 있어도 화음으로 읽지 않는다`() {
        val melody = listOf(60, 64, 67, 72).mapIndexed { beat, midi -> MelodyNote(beat * BEAT, BEAT, midi) }

        assertEquals(emptyList<Chord>(), read(melody))
    }

    @Test
    fun `모르는 마디나 빈 마디가 끼면 그 뒤의 화음만 안다`() {
        val melody = MelodyNote(startTick = TICKS_PER_BAR, lengthTick = TICKS_PER_BAR, midi = 74)
        val before = play(ChordSample.Single(c))
        val after = play(ChordSample.Single(f)).fromBar(2)

        assertEquals(listOf(f), read(before + melody + after))
        assertEquals(listOf(f), read(before + after))
        assertEquals(emptyList<Chord>(), read(before + melody))
    }
}
