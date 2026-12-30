package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordChange
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordSubstitution
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.chord_studio.model.ChordVoicing
import com.kintmin.domain.chord_studio.model.PlacedChords
import com.kintmin.domain.chord_studio.model.ScaleChange
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.ChordStack
import com.kintmin.musictheory.PitchLetter
import com.kintmin.musictheory.PitchName
import com.kintmin.musictheory.Scale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
        assertReadsWhatWasPlayed(ChordKind.entries, FAITHFUL_PATTERNS - ChordPattern.WALTZ)

    @Test
    fun `베이스를 어느 베이스 악기로 쳐도 같은 화음으로 알아듣는다`() {
        val played = play(ChordSample.Linked(progressionOf(listOf(c, f, g, c))))
        val (chip, guitar) = listOf(MelodyInstrument.BASS, MelodyInstrument.BASS_GUITAR).map { bass ->
            val layers = listOf(MelodyNoteLayer(MelodyInstrument.LEAD, played.chords), MelodyNoteLayer(bass, played.bass))
            MelodyScore(layers = layers).chordsBefore(4 * BAR)
        }

        assertEquals(chip, guitar)
    }

    @Test
    fun `왈츠처럼 마디 중간에 끝나 마지막 마디에 베이스가 없어도 알아듣는다`() =
        assertReadsWhatWasPlayed(ChordKind.entries.filter { it.stack == ChordStack.THIRDS }, listOf(ChordPattern.WALTZ))

    private fun scoreOf(progression: ChordProgression, change: ChordChange?, voicing: ChordVoicing = ChordVoicing.CLOSE): MelodyScore =
        performChords(ChordSample.Varied(progression, ChordVariation(change, voicing)), ChordPattern.BLOCK, MelodyInstrument.LEAD).score

    @Test
    fun `화음을 바꾸는 변주를 붙였으면 흐름에 적힌 화음이 아니라 울리는 화음을 읽는다`() {
        val (changed, unchanged) = listOf(ScaleChange(Scale.AEOLIAN), null)
            .map { scoreOf(progressionOf(listOf(c, f, c)), it).chordSections.single().soundingChords() }

        assertEquals(listOf(c, f, c).map { it.copy(kind = ChordKind.MINOR) }, changed)
        assertEquals(listOf(c, f, c), unchanged)
    }

    @Test
    fun `음을 덜어 내거나 빌려 오는 보이싱으로 쳐도 변주가 바꿔 놓은 화음의 이름은 같다`() = ChordVoicing.entries.forEach { voicing ->
        val seventh = ChordProgression(ChordKind.MAJOR_7)
        val sounding = scoreOf(seventh, ScaleChange(Scale.AEOLIAN), voicing).chordSections.single().soundingChords()

        assertEquals("$voicing", listOf(c.copy(kind = ChordKind.MINOR_7)), sounding)
    }

    @Test
    fun `사이에 화음을 끼우는 변주는 흐름의 화음을 그대로 두고, 바꾸는 변주가 부르는 이름에 없는 음은 울리지 않는다`() {
        val inserting =
            listOf(ChordSubstitution.SECONDARY_DOMINANT, ChordSubstitution.TRITONE_SUBSTITUTE, ChordSubstitution.CHROMATIC_SLIDE)
        inserting.forEach { change ->
            POSSIBLE_PROGRESSIONS.forEach { assertEquals(it.chords, scoreOf(it, change).chordSections.single().soundingChords()) }
        }
        (Scale.entries.map(::ScaleChange) + (ChordSubstitution.entries - inserting)).forEach { change ->
            POSSIBLE_PROGRESSIONS.forEach { progression ->
                val score = scoreOf(progression, change)
                val section = score.chordSections.single()
                val chords = section.soundingChords()

                score.layers.flatMap { (it as MelodyNoteLayer).notes }.forEach { note ->
                    val chord = chords[section.cues.last { it.startTick <= note.startTick }.chordIndex]
                    assertTrue("$change $chord $note", chord == null || note.midi % 12 in chord.pitchClasses)
                }
            }
        }
    }

    @Test
    fun `이어 붙인 화음은 울린 순서로 알아듣고 되풀이한 것은 하나로 친다`() {
        assertEquals(listOf(c, f, g, c), read(play(ChordSample.Linked(progressionOf(listOf(c, c, f, g, c))))))
    }

    @Test
    fun `3박 곡에서는 왈츠를 비롯해 어떤 방식으로 이은 화음도 모두 알아듣는다`() {
        val song = MelodyScore(beatsPerBar = 3)
        val chords = listOf(c, f, g, c)

        FAITHFUL_PATTERNS.forEach { pattern ->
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

    private fun paste(
        progression: ChordProgression,
        variation: ChordVariation,
        song: MelodyScore = MelodyScore(),
        tick: Int = 0,
    ): PlacedChords {
        val placement = chordPlacementAt(song, song.msOf(tick), openedLayerIndex = null)
        val sample = ChordSample.Varied(progression, variation)
        return placement.place(performChords(sample, variation.pattern, MelodyInstrument.LEAD, placement = placement))
    }

    private fun MelodyScore.precedingAt(tick: Int): List<Chord> = chordPlacementAt(this, msOf(tick), openedLayerIndex = null).preceding

    @Test
    fun `붙인 화음은 음을 덜어 내거나 어떤 방식으로 쳐도 마지막에 울린 것부터 모두 안다`() {
        val progression = progressionOf(listOf(c, f, g, c))
        ChordVoicing.entries.forEach { voicing ->
            ChordPattern.entries.forEach { pattern ->
                val placed = paste(progression, ChordVariation(voicing = voicing, pattern = pattern))

                val sounded = placed.performance.cues.map { progression.chords[it.chordIndex] }
                val preceding = placed.performance.score.precedingAt(placed.endTick)
                assertEquals("$voicing $pattern", sounded.toSet() to sounded.last(), preceding.toSet() to preceding.last())
            }
        }
    }

    @Test
    fun `붙인 화음에 이어 붙이면 앞에 붙인 것까지 울린 순서로 알고, 화음을 치던 레이어를 지워도 안다`() {
        val shell = ChordVariation(voicing = ChordVoicing.SHELL)
        val first = paste(progressionOf(listOf(c, f)), shell)
        val rest = progressionOf(listOf(g, c), preceding = first.performance.score.precedingAt(first.endTick))
        val second = paste(rest, shell, first.performance.score, first.endTick)

        val song = second.performance.score
        listOf(song, song.withoutLayer(checkNotNull(second.layerIndex))).forEach {
            assertEquals(listOf(c, f, g, c), it.precedingAt(second.endTick))
        }
    }

    @Test
    fun `붙인 화음의 가운데에서는 거기까지 울린 화음만 안다`() {
        val song = paste(progressionOf(listOf(c, f, g)), ChordVariation()).performance.score

        assertEquals(listOf(c, f), song.precedingAt(2 * BAR))
    }

    @Test
    fun `붙인 화음 뒤로 한 마디가 비었거나 그 화음의 소리를 껐으면 앞 화음이 없다`() {
        val placed = paste(progressionOf(listOf(c, f)), ChordVariation(voicing = ChordVoicing.SHELL))
        val song = placed.performance.score
        val muted = song.copy(layers = song.layers.map { (it as MelodyNoteLayer).copy(isMuted = true) })

        assertEquals(emptyList<Chord>(), song.precedingAt(placed.endTick + BAR))
        assertEquals(emptyList<Chord>(), muted.precedingAt(placed.endTick))
    }

    @Test
    fun `붙인 화음 뒤에 직접 찍은 화음이 있으면 그것을 앞 화음으로 안다`() {
        val placed = paste(progressionOf(listOf(c, f)), ChordVariation(voicing = ChordVoicing.SHELL))
        val song = placed.performance.score
        val drawn = play(ChordSample.Single(g)).fromBar(placed.endTick / BAR)
        val layer = MelodyNoteLayer(MelodyInstrument.SOFT_LEAD, drawn.chords + drawn.bass)

        assertEquals(listOf(g), song.copy(layers = song.layers + layer).precedingAt(placed.endTick + BAR))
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
