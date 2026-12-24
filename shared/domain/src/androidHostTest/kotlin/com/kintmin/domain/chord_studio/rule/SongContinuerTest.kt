package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordRole
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.chord_studio.model.PlacedChords
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.domain.chord_studio.model.ThemeFlow
import com.kintmin.domain.chord_studio.model.Tune
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.PitchLetter
import com.kintmin.musictheory.PitchName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class SongContinuerTest {

    private val eFlat = PitchName(PitchLetter.E, accidental = -1)

    /** 으뜸화음이 아닌 화음에서 시작하는 흐름도 있다. */
    private val themeSongs = SongTheme.entries.flatMap { theme ->
        theme.flows.map { theme.songOver(it.progression.movedTo(eFlat), placement = null) }
    }

    private fun MelodyScore.placementAt(tick: Int) = chordPlacementAt(this, msOf(tick), openedLayerIndex = null)

    private fun paste(sample: ChordSample.Varied, song: MelodyScore = MelodyScore(), tick: Int = 0): PlacedChords {
        val placement = song.placementAt(tick)
        return placement.place(performChords(sample, ChordPattern.BLOCK, MelodyInstrument.SOFT_LEAD, placement = placement))
    }

    /** 맨 먼저 권하는 화음을 이은 것. */
    private fun ChordPlacement.continued(): ChordSample.Varied? {
        val soFar = checkNotNull(flowToContinue)
        return continuedBy(soFar + recommendNextChords(soFar).first())
    }

    private val ChordSample.Varied.tuneShape: Tune? get() = tune?.copy(skeleton = emptyList(), formBars = 0)

    @Test
    fun `붙여 둔 곡의 뒤를 이으면 테마와 조, 변주, 가락의 생김새가 그 곡과 같다`() = themeSongs.forEach { song ->
        val pasted = paste(song)

        val continued = checkNotNull(pasted.performance.score.placementAt(pasted.endTick).continued())

        assertEquals(song.theme, continued.theme)
        assertEquals(song.progression.tonality, continued.progression.tonality)
        assertEquals(song.variation, continued.variation)
        assertEquals("$song", song.tuneShape, continued.tuneShape)
    }

    @Test
    fun `이어받은 가락은 화음을 잇는 대로 그 곡의 첫머리와 같은 리듬으로 부른다`() = themeSongs.forEach { song ->
        val pasted = paste(song)
        val placement = pasted.performance.score.placementAt(pasted.endTick)
        val first = checkNotNull(placement.continued())
        val fourth = generateSequence(first.progression) { it + recommendNextChords(it).first() }.elementAt(3)

        val (heard, continued) = listOf(singTune(song, placement = null), singTune(first.copy(progression = fourth), placement))
            .map { checkNotNull(it).rhythms }

        assertEquals("$song", heard.take(continued.size - 1), continued.dropLast(1))
    }

    @Test
    fun `이어받은 가락은 앞 가락의 끝에서 한 옥타브 넘게 뛰지 않는다`() = ThemeFlow.entries.forEach { flow ->
        PitchName.COMMON.forEach { tonic ->
            val song = flow.theme.songOver(flow.progression.movedTo(tonic), placement = null)
            val pasted = paste(song)
            val placement = pasted.performance.score.placementAt(pasted.endTick)

            val last = checkNotNull(singTune(song, placement = null)).skeleton.last().midi
            val first = checkNotNull(singTune(checkNotNull(placement.continued()), placement)).skeleton.first().midi
            assertTrue("$flow $tonic: $last $first", abs(first - last) <= 12)
        }
    }

    @Test
    fun `테마 없이 화음부터 이은 곡도 뒤를 이으면 같은 음을 으뜸음으로 삼는다`() {
        val chords = listOf(PitchLetter.D to ChordKind.MINOR, PitchLetter.G to ChordKind.MAJOR, PitchLetter.C to ChordKind.MAJOR)
            .map { (root, kind) -> Chord(PitchName(root), kind) }
        val pasted = paste(ChordSample.Varied(progressionOf(chords), ChordVariation(pattern = ChordPattern.UP_AND_DOWN)))
        val placement = pasted.performance.score.placementAt(pasted.endTick)
        val soFar = checkNotNull(placement.flowToContinue)

        recommendNextChords(soFar).forEach { next ->
            val continued = checkNotNull(placement.continuedBy(soFar + next))
            assertEquals("$next", chords.first().root, continued.progression.tonic)
            assertEquals(ChordPattern.UP_AND_DOWN, continued.variation.pattern)
        }
    }

    @Test
    fun `가락을 지웠거나 꺼 두었으면, 또는 이을 자리에 이미 멜로디가 있으면 새로 부르지 않는다`() = themeSongs.forEach { song ->
        val pasted = paste(song)
        val score = pasted.performance.score
        val tuneLayerIndex = checkNotNull(score.chordSections.single().layerIndexOf(ChordRole.TUNE))
        val muted = score.copy(
            layers = score.layers.mapIndexed { index, layer ->
                if (index == tuneLayerIndex) (layer as MelodyNoteLayer).copy(isMuted = true) else layer
            },
        )
        val melody = MelodyNoteLayer(MelodyInstrument.LEAD, listOf(MelodyNote(pasted.endTick, BAR, midi = 76)))

        listOf(score.withoutLayer(tuneLayerIndex), muted, score.copy(layers = score.layers + melody)).forEach { changed ->
            val continued = checkNotNull(changed.placementAt(pasted.endTick).continued())

            assertNull("$song", continued.tune)
            assertEquals(song.theme, continued.theme)
        }
    }

    @Test
    fun `직접 찍은 화음 뒤에는 이어받을 곡이 없다`() {
        val pasted = paste(ChordSample.Varied(progressionOf(listOf(Chord(PitchName(PitchLetter.C), ChordKind.MAJOR))), ChordVariation()))
        val drawn = pasted.performance.score.copy(chordSections = emptyList())

        assertNull(drawn.placementAt(pasted.endTick).continued())
    }

    @Test
    fun `같은 테마를 여러 조로 붙인 곡에서는 가까이 붙인 것의 으뜸음을 따른다`() {
        val theme = SongTheme.NIGHT_DRIVE
        val flow = theme.flows.first().progression
        val first = paste(theme.songOver(flow, placement = null))
        val second = paste(theme.songOver(flow.movedTo(eFlat), placement = null), first.performance.score, tick = first.endTick + 8 * BAR)
        val song = second.performance.score

        assertEquals(flow.tonic, song.placementAt(first.endTick).tonicOf(theme))
        assertEquals(eFlat, song.placementAt(second.endTick).tonicOf(theme))
        (SongTheme.entries - theme).forEach { assertNull(song.placementAt(second.endTick).tonicOf(it)) }
    }
}
