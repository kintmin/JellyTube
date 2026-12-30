package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.HeardMelody
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.MAJOR_SCALES
import com.kintmin.musictheory.PitchLetter
import com.kintmin.musictheory.PitchName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MelodyFitterTest {

    private val cMajorScale = MAJOR_SCALES.first()
    private val cFG = progressionOf(listOf(PitchLetter.C, PitchLetter.F, PitchLetter.G).map { Chord(PitchName(it), ChordKind.MAJOR) })

    private fun melodyOf(under: Set<Int>, whole: Set<Int> = under) = HeardMelody(under.associateWith { 1 }, whole.associateWith { 1 })

    /** 다장조로 부르다 [passing] 을 잠깐 부르는 곡. */
    private fun melodyInCMajor(under: Set<Int>, passing: Int) =
        HeardMelody(under.associateWith { 1 }, cMajorScale.associateWith { 2 } + (passing to 1))

    @Test
    fun `화음마다 그 화음이 울리는 동안의 멜로디만 함께 들리는 것으로 본다`() = EMPTY_SONGS.forEach { song ->
        val sixChords = POSSIBLE_PROGRESSIONS.first { it.links.size == 6 }
        listOf(cFG, sixChords.uneven).flatMap { flow -> ChordPattern.entries.map { flow to it } }.forEach { (flow, pattern) ->
            val cues = performChords(ChordSample.Linked(flow), pattern, MelodyInstrument.LEAD, placement = song.atStart()).cues
            val startTick = song.ticksPerBar
            val notes = cues.zipWithNext { cue, next ->
                MelodyNote(startTick + cue.startTick, lengthTick = next.startTick - cue.startTick, midi = 60 + cue.chordIndex)
            }
            val placement = ChordPlacement(
                score = song.copy(layers = listOf(MelodyNoteLayer(MelodyInstrument.LEAD, notes))),
                layerIndex = null,
                startTick = startTick,
            )

            cues.dropLast(1).map { it.chordIndex }.distinct().forEach { index ->
                assertEquals("$pattern $index", setOf(index), placement.melodyUnder(flow.links, index, pattern)?.under?.keys)
            }
        }
    }

    @Test
    fun `드럼과 소리가 꺼진 레이어는 멜로디로 듣지 않는다`() {
        val layer = MelodyNoteLayer(MelodyInstrument.LEAD, listOf(MelodyNote(startTick = 0, lengthTick = BAR, midi = 60)))
        val unheard = listOf(layer.copy(instrument = MelodyInstrument.DRUMS), layer.copy(isMuted = true), layer.copy(volume = 0f))

        val placement = MelodyScore(layers = unheard).atStart()

        assertNull(placement.melodyUnder(emptyList(), 0, ChordPattern.BLOCK))
        assertNull(placement.melodyBottom)
    }

    @Test
    fun `멜로디가 붙일 자리보다 앞에서 내려가거나 잠깐만 내려가면 화음을 그 아래로 내리지 않는다`() {
        val high = List(16) { MelodyNote(startTick = BAR + it * BEAT, lengthTick = BEAT, midi = 72) }
        val lowBefore = MelodyNote(startTick = 0, lengthTick = BAR, midi = 62)
        val lowBriefly = MelodyNote(startTick = 5 * BAR, lengthTick = EIGHTH, midi = 62)
        val song = MelodyScore(layers = listOf(MelodyNoteLayer(MelodyInstrument.LEAD, high + lowBefore + lowBriefly)))

        assertEquals(72, ChordPlacement(song, layerIndex = null, startTick = BAR).melodyBottom)
    }

    @Test
    fun `붙일 자리부터 뒤에 멜로디가 있을 때만 새 멜로디를 얹지 못한다고 한다`() {
        val song = MelodyScore(layers = listOf(MelodyNoteLayer(MelodyInstrument.LEAD, listOf(MelodyNote(BAR, BAR, midi = 72)))))
        val (bassOnly, bassGuitarOnly) = listOf(MelodyInstrument.BASS, MelodyInstrument.BASS_GUITAR).map { bass ->
            song.copy(layers = song.layers.map { (it as MelodyNoteLayer).copy(instrument = bass) })
        }

        val hasMelody = listOf(song to 0, song to BAR, song to 2 * BAR, bassOnly to 0, bassGuitarOnly to 0).map { (score, startTick) ->
            ChordPlacement(score, layerIndex = null, startTick = startTick).hasMelody
        }

        assertEquals(listOf(true, true, false, false, false), hasMelody)
    }

    @Test
    fun `3화음을 펼친 멜로디에는 그 화음을 맨 먼저 권한다`() = PitchName.COMMON.forEach { root ->
        listOf(ChordKind.MAJOR, ChordKind.MINOR).map { Chord(root, it).simplest }.forEach { triad ->
            assertEquals(triad, recommendTriads(melodyOf(triad.pitchClasses)).first())
        }
    }

    @Test
    fun `곡의 조를 벗어나는 음이 든 화음은 함께 들리는 멜로디가 그 음을 부를 때만 어울린다고 한다`() {
        val fSharp = 6
        val dMajor = Chord(PitchName(PitchLetter.D), ChordKind.MAJOR)

        assertFalse(dMajor.suits(melodyInCMajor(under = dMajor.pitchClasses - fSharp, passing = fSharp)))
        assertTrue(dMajor.suits(melodyInCMajor(under = dMajor.pitchClasses, passing = fSharp)))
    }

    @Test
    fun `단조의 이끔음을 부르는 곡에서는 그 음이 든 딸림화음도 곡의 조에 든다`() {
        val gSharp = 8
        val eMajor = Chord(PitchName(PitchLetter.E), ChordKind.MAJOR)
        val under = eMajor.pitchClasses - gSharp

        assertFalse(eMajor.suits(melodyOf(under, whole = cMajorScale)))
        assertTrue(eMajor.suits(melodyInCMajor(under, passing = gSharp)))
    }

    @Test
    fun `함께 들리는 음만으로 가를 수 없으면 곡에 흔한 음이 들어도 곡의 조를 벗어나는 음에서는 시작하지 않는다`() {
        val (d, a) = 2 to 9
        val oftenDAndA = cMajorScale.associateWith { if (it == d || it == a) 10 else 1 }

        val chord = ChordKind.MAJOR.bestFor(HeardMelody(under = mapOf(d to 1), whole = oftenDAndA))

        assertTrue("$chord", cMajorScale.containsAll(chord.pitchClasses))
    }

    @Test
    fun `함께 들리는 멜로디가 없으면 어울리는 화음을 꼽지 않는다`() {
        assertTrue(recommendTriads(melodyOf(under = emptySet(), whole = cMajorScale)).isEmpty())
    }

    @Test
    fun `어떤 종류든 멜로디의 음을 가장 많이 담는 음에서 시작한다`() = ChordKind.entries.forEach { kind ->
        PitchName.COMMON.map { Chord(it, kind) }.forEach { chord ->
            assertEquals("$chord", chord.pitchClasses, kind.bestFor(melodyOf(chord.pitchClasses)).pitchClasses)
        }
    }

    @Test
    fun `여러 화음을 이은 것은 곡의 조로 통째로 옮긴다`() = MAJOR_SCALES.forEachIndexed { tonic, scale ->
        assertEquals(cFG.startingOn(PitchName.COMMON[tonic]), cFG.movedInto(melodyOf(under = emptySet(), whole = scale)))
    }
}
