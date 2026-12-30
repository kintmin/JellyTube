package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordRole
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.chord_studio.model.LinkedChord
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.domain.chord_studio.model.SungTune
import com.kintmin.domain.chord_studio.model.ThemeFlow
import com.kintmin.domain.chord_studio.model.Tune
import com.kintmin.domain.chord_studio.model.TuneContour
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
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

    /** 맨 먼저 권하는 화음을 이은 것. */
    private fun ChordPlacement.continued(): ChordSample.Varied? {
        val soFar = checkNotNull(flowToContinue)
        return continuedBy(soFar + recommendNextChords(soFar).first())
    }

    private val ChordSample.Varied.tuneShape: Tune? get() = tune?.copy(skeleton = emptyList(), formBars = 0, opening = emptyList())

    @Test
    fun `붙여 둔 곡의 뒤를 이으면 테마와 조, 변주, 가락의 생김새가 그 곡과 같다`() = themeSongs.forEach { song ->
        val pasted = paste(song)

        val continued = checkNotNull(pasted.performance.score.placementAt(pasted.endTick).continued())

        assertEquals(song.theme, continued.theme)
        assertEquals(song.progression.tonality, continued.progression.tonality)
        assertEquals(song.variation, continued.variation)
        assertEquals("$song", song.tuneShape, continued.tuneShape)
    }

    /** 화음 [count] 개까지만 잇고 가락도 그만큼 그린 것. */
    private fun ChordSample.Varied.shortenedTo(count: Int): ChordSample.Varied = copy(progression = progression.take(count))
        .let { it.copy(tune = redrawTune(it, placement = null, checkNotNull(tune))) }

    @Test
    fun `한 악절로 맺은 가락을 이어받으면 붙이지 않고 그 자리에서 더 이었을 때와 같은 리듬으로 부른다`() = themeSongs.forEach { song ->
        val nexts = song.progression.links.take(4)
        song.progression.links.indices.map { song.shortenedTo(it + 1) }.filter { checkNotNull(it.tune).formBars <= 8 }.forEach { heard ->
            val pasted = paste(heard)
            val placement = pasted.performance.score.placementAt(pasted.endTick)
            val grown = heard.copy(progression = heard.progression.copy(links = heard.progression.links + nexts))
            val continued = checkNotNull(placement.continued()).let { it.copy(progression = it.progression.copy(links = nexts)) }

            val (there, here) = listOf(singTune(grown, placement = null), singTune(continued, placement)).map { checkNotNull(it).rhythms }
            assertEquals("$heard", there.takeLast(here.size), here)
        }
    }

    private val SungTune.keys: List<Int> get() = skeleton.map { it.midi }

    /** 붙여 둔 [song] 의 뒤에서 화음 [aside] 를 지나 그 곡의 처음으로 돌아가 끝까지 다시 가는 것. */
    private fun ChordPlacement.returningTo(song: ChordSample.Varied, aside: List<LinkedChord> = emptyList()): ChordSample.Varied {
        val returned = checkNotNull(flowToContinue).copy(links = aside + song.progression.links, returns = setOf(aside.sumOf { it.halves }))
        return checkNotNull(continuedBy(returned.take(4))).copy(progression = returned)
    }

    @Test
    fun `붙여 둔 곡의 처음으로 돌아가면 어디서 돌아가든 그 곡을 처음부터 다시 부른다`() =
        (themeSongs + themeSongs.map { it.shortenedTo(4) }).forEach { song ->
            val pasted = paste(song)
            val placement = pasted.performance.score.placementAt(pasted.endTick)
            val aside = song.progression.links.takeLast(1) + song.progression.links.take(3)
            // 다른 데를 들르며 굴곡을 바꾼 것까지 따로 붙여 두었어도 맨 앞에 붙인 것이 곡의 처음이다.
            val visited = checkNotNull(placement.continuedBy(checkNotNull(placement.flowToContinue).copy(links = aside)))
            val redrawn = redrawTune(visited, placement, checkNotNull(visited.tune).copy(contour = TuneContour.WAVE))
            val pastedAgain = paste(visited.copy(tune = redrawn), pasted.performance.score, pasted.endTick)
            val placementAfter = pastedAgain.performance.score.placementAt(pastedAgain.endTick)
            val before = checkNotNull(singTune(song, placement = null))

            listOf(
                singTune(placement.returningTo(song), placement),
                singTune(placement.returningTo(song, aside), placement),
                singTune(placementAfter.returningTo(song), placementAfter),
            ).map { checkNotNull(it) }.forEach { sung ->
                assertEquals("$song", before.keys.dropLast(1), sung.keys.takeLast(before.keys.size).dropLast(1))
                assertEquals("$song", before.rhythms.dropLast(1), sung.rhythms.takeLast(before.keys.size).dropLast(1))
            }
        }

    @Test
    fun `처음으로 돌아간 가락도 시작음을 바꾸면 통째로 옮겨 가고, 굴곡을 바꾸면 새로 그린다`() = themeSongs.forEach { song ->
        fun SungTune.shape() = keys.dropLast(1).zipWithNext { key, next -> next - key }
        val placement = paste(song).let { it.performance.score.placementAt(it.endTick) }
        val returned = placement.returningTo(song)
        val moved = returned.copy(progression = returned.progression.movedTo(PitchName(PitchLetter.F)))

        assertEquals("$song", singTune(returned, placement)?.shape(), singTune(moved, placement)?.shape())

        val tune = checkNotNull(returned.tune)
        val redrawn = TuneContour.entries.map { redrawTune(returned, placement, tune.copy(contour = it)).skeleton.dropLast(1) }
        assertTrue("$song", redrawn.distinct().size > 1)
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
