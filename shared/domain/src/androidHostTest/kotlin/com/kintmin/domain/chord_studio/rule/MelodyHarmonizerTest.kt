package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.PlacedChords
import com.kintmin.domain.chord_studio.model.SongTheme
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
import org.junit.Assert.assertTrue
import org.junit.Test

/** 화음을 네 박씩 치는 방식도 여섯 박씩 치는 방식도 이 길이에 꼭 들어맞는다. */
private const val SPAN = 12 * BEAT

class MelodyHarmonizerTest {

    private val cMajorScale = MAJOR_SCALES.first()
    private val c = Chord(PitchName(PitchLetter.C), ChordKind.MAJOR)
    private val f = Chord(PitchName(PitchLetter.F), ChordKind.MAJOR)
    private val g = Chord(PitchName(PitchLetter.G), ChordKind.MAJOR)
    private val aMinor = Chord(PitchName(PitchLetter.A), ChordKind.MINOR)
    private val dMajor = Chord(PitchName(PitchLetter.D), ChordKind.MAJOR)
    private val eMinor = Chord(PitchName(PitchLetter.E), ChordKind.MINOR)

    /** [startTick] 부터 [ticks] 동안 [chord] 를 한 음씩 펼치는 멜로디. */
    private fun broken(chord: Chord, startTick: Int, ticks: Int = SPAN): List<MelodyNote> = List(ticks / TRIPLET) { index ->
        MelodyNote(startTick + index * TRIPLET, TRIPLET, midi = 72 + chord.pitchClasses.elementAt(index % 3))
    }

    private fun songOf(melody: List<MelodyNote>, song: MelodyScore = MelodyScore()) =
        song.copy(layers = listOf(MelodyNoteLayer(MelodyInstrument.LEAD, melody)))

    /** 다장조로 부르다 오래 쉬고, 장단을 가를 음을 빼고 부르기도 하고, 다장조를 벗어나는 음도 한 번 부르는 멜로디. */
    private val restingMelody = broken(f, startTick = 0) + broken(c, SPAN) + broken(g, 2 * SPAN) + broken(f, 3 * SPAN) +
        broken(eMinor, 6 * SPAN).filterNot { it.midi % 12 == 7 } + broken(dMajor, 7 * SPAN) + broken(c, 11 * SPAN)

    private fun ChordPlacement.performing(sample: ChordSample): PlacedChords =
        place(performChords(sample, ChordPattern.BLOCK, MelodyInstrument.LEAD, placement = this))

    /** 깐 화음마다, 그 화음이 실제로 울리는 동안 [melody] 가 부르는 음과 함께. */
    private fun ChordPlacement.heardUnder(sample: ChordSample.Varied, melody: List<MelodyNote>): List<Pair<Chord, Set<Int>>> {
        val placed = performing(sample)
        val starts = placed.performance.cues.map { it.startTick }
        return placed.performance.cues.zip(starts.drop(1) + placed.endTick) { cue, end ->
            val heard = melody.filter { it.startTick < end && it.endTick > cue.startTick }
            sample.progression.chords[cue.chordIndex] to heard.map { it.midi % 12 }.toSet()
        }
    }

    @Test
    fun `어느 테마든 멜로디가 펼치는 3화음을 그 자리에 깔고, 멜로디가 끝나는 데까지 잇는다`() = EMPTY_SONGS.forEach { song ->
        // 홀수로 세는 곡에서도 화음이 바뀌는 자리와 멜로디가 옮겨 가는 자리가 만난다.
        val span = if (SPAN % (song.beatsPerBar * BEAT) == 0) SPAN else SPAN * song.beatsPerBar
        listOf(0 to span, span to 5 * BEAT).forEach { (startTick, lastTicks) ->
            val melody = listOf(c, aMinor, f, g).flatMapIndexed { index, chord -> broken(chord, index * span, span) } +
                broken(c, startTick = 4 * span, ticks = lastTicks)
            val placement = ChordPlacement(songOf(melody, song), layerIndex = null, startTick = startTick)
            SongTheme.entries.forEach { theme ->
                val sample = theme.harmonize(placement)
                val placed = placement.performing(sample)

                placement.heardUnder(sample, melody).forEach { (chord, heard) ->
                    assertTrue("$theme $chord $heard", chord.pitchClasses.containsAll(heard))
                }
                assertTrue("$theme", placed.performance.cues.last().startTick < melody.last().endTick)
                assertTrue("$theme", placed.endTick >= melody.last().endTick)
            }
        }
    }

    @Test
    fun `뒤에 붙여 둔 화음이 있으면 거기까지만 깐다`() {
        val melody = broken(c, startTick = 0, ticks = 4 * SPAN)
        val later = ChordPlacement(songOf(melody), layerIndex = null, startTick = 2 * SPAN)
        val song = later.performing(SongTheme.FIRST_SNOW.harmonize(later)).performance.score

        SongTheme.entries.forEach { theme ->
            val placement = song.atStart()
            assertEquals("$theme", 2 * SPAN, placement.performing(theme.harmonize(placement)).endTick)
        }
    }

    @Test
    fun `앞 화음이 있으면 거기에 이어서 깐다`() {
        val placement = ChordPlacement(songOf(restingMelody), layerIndex = null, startTick = SPAN, preceding = listOf(f, g))

        SongTheme.entries.forEach { theme -> assertEquals("$theme", listOf(f, g), theme.harmonize(placement).progression.preceding) }
    }

    @Test
    fun `곡의 조를 벗어나는 음은 멜로디가 그 음을 부르는 동안에만 화음에 든다`() {
        val placement = songOf(restingMelody).atStart()

        SongTheme.entries.forEach { theme ->
            placement.heardUnder(theme.harmonize(placement), restingMelody).forEach { (chord, heard) ->
                assertTrue("$theme $chord $heard", (heard + cMajorScale).containsAll(chord.pitchClasses))
            }
        }
    }

    @Test
    fun `테마의 색을 입혀도 멜로디가 화음의 음보다 반음 위에서 울리지 않는다`() {
        val melody = listOf(c, aMinor, f, g).flatMapIndexed { index, chord -> broken(chord, index * SPAN) }
        val placement = songOf(melody).atStart()

        SongTheme.entries.forEach { theme ->
            placement.heardUnder(theme.harmonize(placement), melody).forEach { (chord, heard) ->
                assertTrue("$theme $chord $heard", heard.none { (it + 11) % 12 in chord.pitchClasses })
            }
        }
    }

    @Test
    fun `모양이 정해져 멜로디 아래로 내려 놓을 수 없는 화음은 깔지 않는다`() {
        val melody = listOf(c, aMinor, f, g).flatMapIndexed { index, chord -> broken(chord, index * SPAN) }

        SongTheme.entries.forEach { theme ->
            val chords = theme.harmonize(songOf(melody).atStart()).progression.chords
            assertTrue("$theme $chords", chords.none { it.kind.isDefinedByShape })
        }
    }

    @Test
    fun `멜로디가 비워 둔 데가 있으면 테마마다 다른 화음을 깐다`() {
        val placement = songOf(restingMelody).atStart()

        val byTheme = SongTheme.entries.associateWith { theme -> theme.harmonize(placement).progression.chords }

        assertEquals("$byTheme", SongTheme.entries.size, byTheme.values.distinct().size)
    }

    @Test
    fun `3화음 하나만 펼치는 멜로디는 장단이 같은 테마에서 그 화음을 으뜸화음으로 본다`() = PitchName.COMMON.forEach { root ->
        listOf(SongTheme.SUMMER_FESTIVAL to ChordKind.MAJOR, SongTheme.RAINY_WINDOW to ChordKind.MINOR).forEach { (theme, kind) ->
            val chord = Chord(root, kind)
            val tonality = theme.harmonize(songOf(broken(chord, startTick = 0)).atStart()).progression.tonality

            assertEquals("$chord", root.pitchClass, tonality?.tonic?.pitchClass)
            assertTrue("$chord $tonality", tonality?.pitchClasses.orEmpty().containsAll(chord.pitchClasses))
        }
    }
}
