package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordPhrase
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.chord_studio.model.ContrastFlow
import com.kintmin.domain.chord_studio.model.LinkedChord
import com.kintmin.domain.chord_studio.model.PhraseGoal
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.domain.chord_studio.model.ThemeFlow
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.ChordQuality
import com.kintmin.musictheory.PitchLetter
import com.kintmin.musictheory.PitchName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhraseRecommenderTest {

    private val eFlat = PitchName(PitchLetter.E, accidental = -1)
    private val feelings: List<ChordFeeling?> = listOf(null) + ChordFeeling.entries

    /** 이름은 달라도 근음과 치는 건반이 같으면 같은 화음이다. */
    private val List<Chord>.names: List<Pair<Int, ChordKind>> get() = map { it.root.pitchClass to it.kind }
    private val ChordPhrase.chords: List<Chord> get() = links.map { it.chord }

    private fun ChordProgression.phrases(feeling: ChordFeeling? = null, theme: SongTheme? = null): List<ChordPhrase> =
        recommendPhrases(ChordSample.Varied(this, ChordVariation(), theme = theme), feeling, placement = null)

    private fun progressionOf(vararg chords: Pair<PitchLetter, ChordKind>) =
        progressionOf(chords.map { (root, kind) -> Chord(PitchName(root), kind) })

    /** 으뜸음을 [tonic] 으로 옮긴 흐름의 앞 절반을 권한 것인가. */
    private fun ChordPhrase.opensIn(tonic: PitchName): Boolean =
        flow?.progression?.movedTo(tonic)?.chords?.take(4)?.names == chords.names

    @Test
    fun `흐름의 앞 절반을 지나왔으면 어느 느낌을 따르든 그 뒤 절반을 맨 먼저 권한다`() = ThemeFlow.entries.forEach { flow ->
        val whole = flow.progression.movedTo(eFlat)
        val elsewhere = flow.theme.flows.first { it != flow }.progression.movedTo(eFlat)
        val halves = listOf(whole.take(4), elsewhere.copy(links = elsewhere.links + whole.links.take(4)))

        halves.forEach { half ->
            val themed = half.phrases(flow.theme.feeling, flow.theme)
            (feelings.map { half.phrases(it) } + listOf(themed)).forEach { phrases ->
                assertEquals("$flow", whole.chords.drop(4).names, phrases.first().chords.names)
            }
        }
    }

    @Test
    fun `얹은 색이 달라도 지나온 흐름을 알아본다`() {
        val triads = progressionOf(
            PitchLetter.A to ChordKind.MINOR,
            PitchLetter.F to ChordKind.MAJOR,
            PitchLetter.C to ChordKind.MAJOR,
            PitchLetter.G to ChordKind.MAJOR,
        )

        val next = triads.phrases().first()

        assertEquals(ThemeFlow.WET_GLASS, next.flow)
        assertEquals(PhraseGoal.SECOND_HALF, next.goal)
    }

    @Test
    fun `흐름의 첫 화음에 막 들어섰으면 그 나머지로 넷을 채우는 것을, 새로 넷을 잇는 것보다 먼저 권한다`() = ThemeFlow.entries.forEach { flow ->
        val whole = flow.progression.movedTo(eFlat)

        listOf(whole.take(1), whole + whole.links.first()).forEach { entered ->
            val phrases = entered.phrases(flow.theme.feeling, flow.theme)
            assertTrue("$flow", whole.chords.subList(1, 4).names in phrases.map { it.chords.names })
        }
        val counts = whole.take(1).phrases(flow.theme.feeling).map { it.links.size }
        assertEquals("$flow", counts.sorted(), counts)
    }

    @Test
    fun `어떤 화음 뒤에서 어느 느낌을 골라도 그 느낌의 흐름으로 벗어날 길이 있고, 같은 화음을 두 번 권하지 않는다`() =
        (POSSIBLE_PROGRESSIONS + ThemeFlow.entries.map { it.progression }).forEach { progression ->
            feelings.forEach { feeling ->
                val phrases = progression.phrases(feeling)
                val themes = phrases.filter { it.goal == PhraseGoal.NEW_FLOW }.mapNotNull { it.flow?.theme }

                assertTrue("$feeling $progression", themes.isNotEmpty())
                assertTrue("$feeling $progression", themes.all { feeling == null || feeling in it.feelings })
                assertEquals("$feeling $progression", phrases.size, phrases.distinctBy { it.chords.names }.size)
                // 느낌이 정해지지 않았으면 한 테마로 몰지 않는다.
                if (feeling == null) assertTrue("$progression", themes.size > 1 && themes.distinct().size == themes.size)
            }
        }

    @Test
    fun `테마의 느낌을 따르는 동안에는 그 테마의 흐름을 그 곡의 조로, 다른 느낌을 고르면 그 느낌의 흐름을 권한다`() =
        ThemeFlow.entries.forEach { flow ->
            val song = flow.progression.movedTo(eFlat)

            ChordFeeling.entries.forEach { feeling ->
                song.phrases(feeling, flow.theme).filter { it.flow != null }.forEach { phrase ->
                    val next = checkNotNull(phrase.flow)
                    assertTrue("$flow $feeling $next", feeling in next.theme.feelings)
                    if (feeling in flow.theme.feelings) {
                        assertEquals(flow.theme, next.theme)
                        assertEquals("$flow $next", next.progression.movedTo(eFlat).chords.take(4).names, phrase.chords.names)
                    }
                }
            }
        }

    @Test
    fun `으뜸화음이 아닌 화음에서 시작한 곡에도 앞 화음이 든 조로 흐름을 옮겨 권한다`() {
        val twoFiveOne = progressionOf(
            PitchLetter.D to ChordKind.MINOR_7, PitchLetter.G to ChordKind.DOMINANT_7, PitchLetter.C to ChordKind.MAJOR,
        )

        assertTrue(twoFiveOne.phrases(ChordFeeling.NOSTALGIC).all { it.opensIn(PitchName(PitchLetter.C)) })
    }

    @Test
    fun `화음 하나에서 장단이 다른 흐름을 고르면 음이 같은 나란한조로 옮겨 권한다`() {
        val major = progressionOf(PitchLetter.C to ChordKind.MAJOR)
        val minor = progressionOf(PitchLetter.A to ChordKind.MINOR)

        assertTrue(major.phrases(ChordFeeling.SAD).flows().all { it.opensIn(PitchName(PitchLetter.A)) })
        assertTrue(minor.phrases(ChordFeeling.NOSTALGIC).flows().all { it.opensIn(PitchName(PitchLetter.C)) })
    }

    @Test
    fun `느낌이 정해지지 않은 곡에는 첫 화음이 으뜸화음이고 화음의 두께가 비슷한 흐름을 먼저 권한다`() {
        val triads = progressionOf(PitchLetter.C to ChordKind.MAJOR, PitchLetter.F to ChordKind.MAJOR, PitchLetter.G to ChordKind.MAJOR)
        val sevenths = triads.copy(links = triads.links.map { it.copy(chord = it.chord.copy(kind = ChordKind.MAJOR_7)) })

        listOf(triads, sevenths).forEach { song -> assertTrue(song.phrases().all { it.opensIn(PitchName(PitchLetter.C)) }) }
        assertTrue(triads.phrases().first().chords.all { it.pitchClasses.size == 3 })
        assertTrue(sevenths.phrases().first().chords.all { it.pitchClasses.size > 3 })
    }

    private fun List<ChordPhrase>.twoFiveOnes(): List<ChordPhrase> = filter { it.goal == PhraseGoal.TWO_FIVE_ONE }
    private fun List<ChordPhrase>.flows(): List<ChordPhrase> = filter { it.goal == PhraseGoal.NEW_FLOW }

    @Test
    fun `단화음 하나에서 시작하면 그것을 2도로 본 2-5-1 도 권하고, 이으면 네 칸을 채워 1도에서 맺으며 그 1도가 으뜸화음이 된다`() =
        listOf(ChordKind.MINOR, ChordKind.MINOR_7, ChordKind.MINOR_9).forEach { kind ->
            val start = progressionOf(PitchLetter.D to kind)

            listOf(null, start.leadingFeeling).forEach { feeling ->
                val linked = start + start.phrases(feeling).twoFiveOnes().single()

                assertEquals("$kind", listOf(2, 7, 0), linked.chords.map { it.root.pitchClass })
                assertEquals(
                    "$kind",
                    listOf(ChordQuality.MINOR, ChordQuality.DOMINANT, ChordQuality.MAJOR),
                    linked.chords.map { it.kind.quality },
                )
                assertEquals("$kind", 4, linked.slotCount)
                assertEquals("$kind", 0, linked.tonic.pitchClass)
            }
        }

    @Test
    fun `조를 아는 곡에서는 마지막 화음이 그 조의 2도일 때만 2-5-1 을 권하고 조는 그대로 둔다`() {
        val inMajor = progressionOf(PitchLetter.C to ChordKind.MAJOR, PitchLetter.D to ChordKind.MINOR)
        val third = progressionOf(PitchLetter.C to ChordKind.MAJOR, PitchLetter.E to ChordKind.MINOR)
        val homes = listOf(ThemeFlow.WET_GLASS, ThemeFlow.BETWEEN_SIGNALS).map { it.progression.take(1) }

        val linked = inMajor + inMajor.phrases().twoFiveOnes().single()

        assertEquals(listOf(0, 2, 7, 0), linked.chords.map { it.root.pitchClass })
        assertEquals(0, linked.tonic.pitchClass)
        (homes + third).forEach { assertEquals("$it", emptyList<ChordPhrase>(), it.phrases().twoFiveOnes()) }
    }

    @Test
    fun `이미 부르던 가락이 있으면 2-5-1 을 이어도 으뜸음을 옮기지 않는다 - 옮기면 가락이 다른 높이로 간다`() {
        val sample = ChordSample.Varied(progressionOf(PitchLetter.D to ChordKind.MINOR_7), ChordVariation())
        val song = sample.copy(tune = recommendTunes(sample, placement = null, feeling = null, count = 1).single())

        val linked = song.progression + recommendPhrases(song, feeling = null, placement = null).twoFiveOnes().single()

        assertEquals(song.progression.tonic, linked.tonic)
    }

    @Test
    fun `2-5-1 을 쓰지 않는 느낌을 고르면 권하지 않는다`() {
        val start = progressionOf(PitchLetter.D to ChordKind.MINOR_7)

        assertEquals(emptyList<ChordPhrase>(), start.phrases(ChordFeeling.SCARY).twoFiveOnes())
    }

    @Test
    fun `이은 화음을 통째로 옮기면 권하는 것도 그만큼만 옮겨 간다`() = POSSIBLE_PROGRESSIONS.forEach { progression ->
        feelings.forEach { feeling ->
            fun recommended(start: ChordProgression) = start.phrases(feeling).map { phrase ->
                phrase.flow to phrase.chords.map { (it.root.pitchClass - start.chords.first().root.pitchClass).mod(12) to it.kind }
            }

            assertEquals("$feeling $progression", recommended(progression), recommended(progression.startingOn(eFlat)))
        }
    }

    @Test
    fun `한꺼번에 이은 화음에도 하나씩 이을 때와 같은 길의 이름이 붙는다`() = POSSIBLE_PROGRESSIONS.forEach { progression ->
        progression.phrases().forEach { phrase ->
            val linked = progression + phrase
            val count = phrase.links.size

            assertEquals(progressionOf(linked.chords).links.takeLast(count).map { it.move }, linked.links.takeLast(count).map { it.move })
        }
    }

    private val List<LinkedChord>.halves: List<Pair<Int, ChordKind>> get() = flatMap { link -> List(link.halves) { link.chord } }.names

    @Test
    fun `처음으로 돌아가는 길은 처음 네 칸을 화음의 길이까지 되풀이하고, 네 칸이 안 되면 없다`() =
        POSSIBLE_PROGRESSIONS.filter { it.links.size > 1 }.map { it.uneven }.forEach { progression ->
            val returning = progression.phrases().single { it.goal == PhraseGoal.OPENING }

            assertEquals("$progression", progression.links.halves.take(8), returning.links.halves)
            assertTrue("$progression", progression.take(3).phrases().none { it.goal == PhraseGoal.OPENING })
        }

    @Test
    fun `다른 흐름을 지나 처음으로 돌아가는 화음을 이으면 거기부터 가락도 처음의 뼈대로 돌아온다`() = ThemeFlow.entries.forEach { flow ->
        val song = flow.theme.songOver(flow.progression, placement = null)
        val phrases = recommendPhrases(song, flow.theme.feeling, placement = null)
        val aside = song.progression + phrases.first { it.flow != null }
        val returned = aside + phrases.single { it.goal == PhraseGoal.OPENING }

        val keys = checkNotNull(singTune(song.copy(progression = returned), placement = null)).skeleton.map { it.midi }
        val bars = keys.size / 4
        assertEquals("$flow", keys.take(bars).dropLast(1), keys.takeLast(bars).dropLast(1))
        assertEquals("$flow", emptySet<Int>(), aside.returns)
    }

    private fun ChordProgression.contrasts(feeling: ChordFeeling? = null, theme: SongTheme? = null): List<ContrastFlow> =
        recommendContrasts(ChordSample.Varied(this, ChordVariation(), theme = theme), feeling)

    @Test
    fun `곡을 펼칠 때 벗어날 흐름은 같은 테마에서 그 곡의 조로 권하되, 만든 토막과 같은 흐름은 맨 뒤에 둔다`() = ThemeFlow.entries.forEach { flow ->
        feelings.forEach { feeling ->
            val contrasts = flow.progression.movedTo(eFlat).contrasts(feeling, flow.theme)

            assertEquals("$flow $feeling", (flow.theme.flows - flow).toSet(), contrasts.dropLast(1).map { it.flow }.toSet())
            assertEquals("$flow $feeling", flow, contrasts.last().flow)
            contrasts.forEach { assertEquals("$flow", it.flow.progression.movedTo(eFlat).chords.names, it.progression.chords.names) }
        }
    }

    @Test
    fun `네 칸짜리 토막에서는 벗어날 흐름도 네 칸만 간다`() = ThemeFlow.entries.forEach { flow ->
        val contrasts = flow.progression.take(4).contrasts(theme = flow.theme)

        contrasts.forEach { assertEquals("$flow", it.flow.progression.chords.take(4).size, it.progression.slotCount) }
    }

    @Test
    fun `테마 없이 이은 화음에도 어느 느낌으로든 서로 다르게 벗어날 길이 둘은 있다`() = POSSIBLE_PROGRESSIONS.forEach { progression ->
        feelings.forEach { feeling ->
            val flows = progression.contrasts(feeling).map { it.flow }

            assertTrue("$feeling $progression", flows.distinct().size >= 2)
            assertTrue("$feeling $progression", flows.all { feeling == null || feeling in it.theme.feelings })
        }
    }

    private fun ChordPlacement.openingOf(song: ChordSample.Varied): List<Pair<Int, ChordKind>> =
        recommendPhrases(song, feeling = null, placement = this).single { it.goal == PhraseGoal.OPENING }.links.halves

    @Test
    fun `곡에 이어 붙이는 동안에는 맨 앞에 붙인 곡의 처음으로, 새로 부르기 시작한 가락이 있으면 그 처음으로 돌아간다`() {
        val flow = SongTheme.RAINY_WINDOW.flows.first().progression
        val song = SongTheme.RAINY_WINDOW.songOver(checkNotNull(flow.splitting(0)).replacing(1, flow.chords.last()), placement = null)
        val first = paste(song)
        val behind = first.performance.score.placementAt(first.endTick)
        val aside = checkNotNull(behind.continuedBy(checkNotNull(behind.flowToContinue).copy(links = flow.links.takeLast(4))))
        val second = paste(aside, first.performance.score, first.endTick)
        val last = second.performance.score.placementAt(second.endTick)
        val opening = song.progression.links.halves.take(8)

        assertEquals(opening, last.openingOf(checkNotNull(last.precedingSong).copy(progression = checkNotNull(last.flowToContinue))))
        assertEquals(opening, behind.openingOf(aside))

        val anew = SongTheme.FIRST_SNOW.run { songOver(flows.first().progression.after(behind.preceding), behind) }
        assertEquals(anew.progression.links.halves.take(8), behind.openingOf(anew))
    }
}
