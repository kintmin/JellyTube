package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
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

    private fun play(
        sample: ChordSample,
        pattern: ChordPattern = ChordPattern.BLOCK,
        song: MelodyScore = MelodyScore(),
    ): List<MelodyNote> = performChords(sample, pattern, MelodyInstrument.LEAD, song = song)
        .score.layers.filterIsInstance<MelodyNoteLayer>().single().notes

    private fun List<MelodyNote>.fromBar(bar: Int) = map { it.copy(startTick = it.startTick + bar * BAR) }

    /** 마지막 음이 끝나는 마디의 다음 마디에서 알아들은 앞 화음. */
    private fun read(notes: List<MelodyNote>, bar: Int = BAR): List<Chord> {
        val nextBar = (notes.maxOf { it.endTick } + bar - 1) / bar
        return MelodyNoteLayer(MelodyInstrument.LEAD, notes).chordsBefore(nextBar * bar, bar)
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
    fun `3박 곡에서는 왈츠를 비롯해 어떤 방식으로 이은 화음도 모두 알아듣는다`() {
        val song = MelodyScore(beatsPerBar = 3)
        val chords = listOf(c, f, g, c)

        ChordPattern.FAITHFUL.forEach { pattern ->
            assertEquals("$pattern", chords, read(play(ChordSample.Linked(progressionOf(chords)), pattern, song), song.ticksPerBar))
        }
    }

    @Test
    fun `한 음씩 부르는 멜로디는 촘촘하거나 화음의 음으로만 되어 있어도 화음으로 읽지 않는다`() {
        fun melody(keys: List<Int>, length: Int) = keys.mapIndexed { index, midi -> MelodyNote(index * length, length, midi) }

        assertEquals(emptyList<Chord>(), read(melody(listOf(60, 64, 67, 72), length = BEAT)))
        assertEquals(emptyList<Chord>(), read(melody(listOf(62, 64, 66, 67, 69, 67, 66, 64), length = EIGHTH)))
        assertEquals(emptyList<Chord>(), read(melody(listOf(62, 66, 69, 74, 69, 66), length = EIGHTH), bar = 3 * BEAT))
    }

    @Test
    fun `모르는 마디나 빈 마디가 끼면 그 뒤의 화음만 안다`() {
        val melody = MelodyNote(startTick = BAR, lengthTick = BAR, midi = 74)
        val before = play(ChordSample.Single(c))
        val after = play(ChordSample.Single(f)).fromBar(2)

        assertEquals(listOf(f), read(before + melody + after))
        assertEquals(listOf(f), read(before + after))
        assertEquals(emptyList<Chord>(), read(before + melody))
    }
}
