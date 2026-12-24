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

    /** 화음을 치는 레이어의 음표와, 다른 레이어에서 치는 베이스의 음표. */
    private class Played(val chords: List<MelodyNote>, val bass: List<MelodyNote>) {
        operator fun plus(other: Played) = Played(chords + other.chords, bass + other.bass)
        fun fromBar(bar: Int) = Played(chords.fromBar(bar), bass.fromBar(bar))
        private fun List<MelodyNote>.fromBar(bar: Int) = map { it.copy(startTick = it.startTick + bar * BAR) }
    }

    private fun play(sample: ChordSample, pattern: ChordPattern = ChordPattern.BLOCK, song: MelodyScore = MelodyScore()): Played {
        val (chords, bass) = performChords(sample, pattern, MelodyInstrument.LEAD, placement = song.atStart())
            .score.layers.map { (it as MelodyNoteLayer).notes }
        return Played(chords, bass)
    }

    /** 마지막 음이 끝나는 마디의 다음 마디에서 알아들은 앞 화음. */
    private fun read(played: Played, song: MelodyScore = MelodyScore()): List<Chord> {
        val bar = song.ticksPerBar
        val nextBar = ((played.chords + played.bass).maxOf { it.endTick } + bar - 1) / bar
        val layers = listOf(MelodyNoteLayer(MelodyInstrument.LEAD, played.chords), MelodyNoteLayer(MelodyInstrument.BASS, played.bass))
        return song.copy(layers = layers).chordsBefore(nextBar * bar)[0].orEmpty()
    }

    private fun assertReadsWhatWasPlayed(kinds: List<ChordKind>, patterns: List<ChordPattern>) = kinds.forEach { kind ->
        PitchName.COMMON.map { Chord(it, kind).simplest }.forEach { chord ->
            patterns.forEach { pattern ->
                val played = play(ChordSample.Single(chord), pattern)
                val inOneLayer = Played(chords = played.chords + played.bass, bass = emptyList())

                assertEquals("$pattern", listOf(chord), read(played))
                assertEquals("$pattern", listOf(chord), read(inOneLayer))
            }
        }
    }

    @Test
    fun `한 마디나 두 마디에 치는 화음은 베이스가 다른 레이어에 있어도 어떤 종류를 어느 음에서 쳐도 알아듣는다`() =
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
            assertEquals("$pattern", chords, read(play(ChordSample.Linked(progressionOf(chords)), pattern, song), song))
        }
    }

    @Test
    fun `한 음씩 부르는 멜로디는 촘촘하거나 화음의 음으로만 되어 있어도, 베이스가 있어도 화음으로 읽지 않는다`() {
        fun assertNotRead(keys: List<Int>, length: Int, song: MelodyScore = MelodyScore()) {
            val melody = keys.mapIndexed { index, midi -> MelodyNote(index * length, length, midi) }
            val root = MelodyNote(startTick = 0, lengthTick = song.ticksPerBar, midi = keys.first() % 12 + 36)

            listOf(emptyList(), listOf(root)).forEach { assertEquals("$keys $it", emptyList<Chord>(), read(Played(melody, it), song)) }
        }

        assertNotRead(listOf(60, 64, 67, 72), length = BEAT)
        assertNotRead(listOf(62, 64, 66, 67, 69, 67, 66, 64), length = EIGHTH)
        assertNotRead(listOf(60, 64, 67, 72, 76, 72, 67, 64), length = EIGHTH)
        assertNotRead(listOf(62, 66, 69, 74, 69, 66), length = EIGHTH, song = MelodyScore(beatsPerBar = 3))
    }

    @Test
    fun `모르는 마디나 빈 마디가 끼면 그 뒤의 화음만 안다`() {
        val melody = Played(chords = listOf(MelodyNote(startTick = BAR, lengthTick = BAR, midi = 74)), bass = emptyList())
        val before = play(ChordSample.Single(c))
        val after = play(ChordSample.Single(f)).fromBar(2)

        assertEquals(listOf(f), read(before + melody + after))
        assertEquals(listOf(f), read(before + after))
        assertEquals(emptyList<Chord>(), read(before + melody))
    }
}
