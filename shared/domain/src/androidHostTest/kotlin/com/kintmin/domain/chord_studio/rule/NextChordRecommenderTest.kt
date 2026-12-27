package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordEra
import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordGenre
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.HeardMelody
import com.kintmin.domain.chord_studio.model.LinkedChord
import com.kintmin.domain.chord_studio.model.ThemeFlow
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
import kotlin.random.Random

class NextChordRecommenderTest {

    private val Chord.key get() = root.pitchClass to kind

    private fun nextsOf(first: ChordKind): List<LinkedChord> = recommendNextChords(ChordProgression(first))

    /** [chord] 를 펼친 멜로디. */
    private fun melodyOf(chord: Chord) = chord.pitchClasses.associateWith { 1 }.let { HeardMelody(under = it, whole = it) }

    @Test
    fun `어떤 화음에서 시작해 아무렇게나 이어도 새로 갈 곳이 늘 있다`() {
        val random = Random(seed = 1)
        ChordKind.entries.forEach { first ->
            var progression = ChordProgression(first)
            repeat(10) {
                val last = progression.links.last().chord
                val nexts = recommendNextChords(progression)

                assertTrue("$progression", nexts.isNotEmpty())
                assertTrue("$progression", nexts.none { it.chord.key == last.key })
                assertEquals("$progression", nexts.distinctBy { it.chord.key }, nexts)
                progression += nexts.random(random)
            }
        }
    }

    @Test
    fun `어떤 화음에서 시작해 무엇을 골라 이어도 느낌과 시대, 장르마다 갈 곳이 늘 있다`() {
        val random = Random(seed = 1)
        val choices = ChordFeeling.entries.map { it to null } + (ChordEra.entries + ChordGenre.entries).map { null to it }
        ChordKind.entries.forEach { first ->
            var progression = ChordProgression(first)
            repeat(10) {
                val nexts = recommendNextChords(progression)
                val matchings = choices.map { (feeling, style) -> nexts.arrangedFor(feeling, style).matching }

                choices.zip(matchings).forEach { (choice, matching) -> assertTrue("$progression $choice", matching.isNotEmpty()) }
                progression += matchings.random(random).random(random)
            }
        }
    }

    @Test
    fun `장3화음과 단3화음 다음에는 이름 붙은 길만으로 어느 느낌으로든 이을 수 있다`() {
        listOf(ChordKind.MAJOR, ChordKind.MINOR).forEach { first ->
            val feelings = nextsOf(first).filter { it.move != null }.flatMap { it.impression.feelings }.toSet()

            assertEquals("$first", ChordFeeling.entries.toSet(), feelings)
        }
    }

    @Test
    fun `고른 느낌과 장르에 모두 맞는 화음을 앞에 놓고 이름 붙은 길은 감추지 않는다`() {
        val nexts = nextsOf(ChordKind.MAJOR)

        val (matching, others) = nexts.arrangedFor(ChordFeeling.COZY, ChordGenre.JAZZ)

        assertTrue(matching.isNotEmpty())
        assertTrue(matching.all { ChordFeeling.COZY in it.impression.feelings && ChordGenre.JAZZ in it.styles })
        assertEquals(nexts.filter { it.move != null && it !in matching }, others)
    }

    @Test
    fun `아무것도 고르지 않으면 이름 붙은 길만 권한다`() {
        val nexts = nextsOf(ChordKind.MAJOR)

        val (matching, others) = nexts.arrangedFor(feeling = null, style = null)

        assertEquals(nexts.filter { it.move != null }, matching)
        assertEquals(emptyList<LinkedChord>(), others)
    }

    @Test
    fun `느낌을 고르지 않으면 다른 느낌으로 넘어간 뒤에도 첫 화음의 느낌을 따른다`() {
        val dream = ChordProgression(ChordKind.DREAM)
        val away = dream + nextsOf(ChordKind.DREAM).first { it.chord.kind == ChordKind.MAJOR }

        assertEquals(ChordKind.DREAM.impression.feelings.first(), away.leadingFeeling)
    }

    @Test
    fun `맨 3화음과 풀리려는 화음에서 시작하면 한 느낌으로 좁히지 않는다`() {
        listOf(
            ChordKind.MAJOR, ChordKind.MINOR, ChordKind.DOMINANT_7, ChordKind.DIMINISHED, ChordKind.AUGMENTED, ChordKind.SUS_4,
        ).forEach { assertNull("$it", ChordProgression(it).leadingFeeling) }
    }

    @Test
    fun `3화음은 닿는 길마다 느낌이 다르고 장단을 가를 수 없는 화음은 어느 길로 닿아도 제 느낌이다`() {
        val triads = nextsOf(ChordKind.MAJOR).filter { it.chord.kind == ChordKind.MINOR }
        assertTrue(triads.distinctBy { it.impression }.size > 1)

        val dreams = nextsOf(ChordKind.DREAM).filter { it.chord.kind == ChordKind.DREAM }
        assertTrue(dreams.distinctBy { it.move }.size > 1)
        dreams.forEach { assertEquals("$it", ChordKind.DREAM.impression, it.impression) }
    }

    @Test
    fun `처음 화음과 쌓은 방식이 같은 화음을 먼저 권한다`() {
        ChordKind.entries.forEach { first ->
            val isSameStack = nextsOf(first).map { it.chord.kind.stack == first.stack }

            assertEquals("$first", isSameStack.sortedDescending(), isSameStack)
        }
    }

    @Test
    fun `이름 붙은 길이 없는 화음은 종류마다 한 자리로만 권한다`() {
        ChordKind.entries.forEach { first ->
            val kinds = nextsOf(first).filter { it.move == null }.map { it.chord.kind }

            assertEquals("$first", kinds.distinct(), kinds)
        }
    }

    @Test
    fun `장단을 가를 수 없는 화음은 앞 화음과 같은 조에 드는 자리가 있으면 그 자리로 권한다`() {
        val previous = ChordProgression(ChordKind.MAJOR).chords.last()
        nextsOf(ChordKind.MAJOR).map { it.chord }.filter { it.kind.quality == null }.forEach { chord ->
            val isPossible = PitchName.COMMON.any { Chord(it, chord.kind).sharesScaleWith(previous) }

            assertEquals("$chord", isPossible, chord.sharesScaleWith(previous))
        }
    }

    @Test
    fun `지금 화음에서 음만 빼거나 더한 것은 다음 화음으로 권하지 않는다`() {
        ChordKind.entries.map { ChordProgression(it).links.last().chord }.forEach { previous ->
            nextsOf(previous.kind).filter { it.move == null }.map { it.chord }.forEach { next ->
                val isThinned = previous.pitchClasses.containsAll(next.pitchClasses)
                val isStacked = next.root == previous.root && next.pitchClasses.containsAll(previous.pitchClasses)

                assertFalse("$previous $next", isThinned || isStacked)
            }
        }
    }

    @Test
    fun `추천을 따라 이은 화음은 화음만 나열해도 같은 길로 읽힌다`() {
        val home = ChordProgression(ChordKind.MAJOR)
        recommendNextChords(home).map { home + it }.forEach { followed ->
            assertEquals(followed, progressionOf(followed.chords))
            assertEquals(followed.links.drop(1), progressionOf(followed.chords.drop(1), preceding = home.chords).links)
        }
    }

    @Test
    fun `다른 앞 화음에 다시 이어도 화음과 조는 그대로다`() {
        val flow = ThemeFlow.entries.first().progression
        val preceding = ChordProgression(ChordKind.MAJOR).chords

        val moved = flow.after(preceding)

        assertEquals(preceding + flow.chords, moved.allChords)
        assertEquals(flow.tonality, moved.tonality)
    }

    @Test
    fun `이은 화음을 통째로 옮기면 권하는 화음도 같은 거리만큼 옮겨진다`() = ChordKind.entries.forEach { first ->
        val expected = nextsOf(first).map { it.chord.key }
        PitchName.COMMON.forEach { root ->
            val moved = recommendNextChords(ChordProgression(first).startingOn(root)).map { it.chord }

            assertEquals("$root $first", expected, moved.map { (it.root.pitchClass - root.pitchClass).mod(12) to it.kind })
        }
    }

    @Test
    fun `만들던 곡의 앞 화음 뒤에는 그 화음을 골라 이을 때와 같은 화음을 권한다`() = ChordKind.entries.forEach { first ->
        val chosen = ChordProgression(first)
        val heard = ChordProgression(links = emptyList(), preceding = chosen.chords)

        assertEquals("$first", recommendNextChords(chosen), recommendNextChords(heard))
        assertEquals("$first", chosen.leadingFeeling, heard.leadingFeeling)
    }

    @Test
    fun `멜로디에 부딪치는 화음은 뒤로 미룰 뿐 감추지 않는다`() {
        val nexts = recommendNextChords(ChordProgression(ChordKind.MAJOR), melodyOf(Chord(PitchName.COMMON[5], ChordKind.MAJOR)))

        val isSuiting = nexts.map { it.chord.suits(melodyOf(Chord(PitchName.COMMON[5], ChordKind.MAJOR))) }
        assertEquals(isSuiting.sortedDescending(), isSuiting)
        assertTrue(nexts.map { it.chord.key }.containsAll(nextsOf(ChordKind.MAJOR).filter { it.move != null }.map { it.chord.key }))
    }

    @Test
    fun `멜로디에 어울리는 3화음은 이름 붙은 길이 없어도 권하되 앞 화음은 다시 권하지 않는다`() {
        val home = ChordProgression(ChordKind.MAJOR)
        val triads = PitchName.COMMON.flatMap { root -> listOf(ChordKind.MAJOR, ChordKind.MINOR).map { Chord(root, it) } }

        triads.forEach { triad ->
            val melody = melodyOf(triad)
            val keys = recommendNextChords(home, melody).arrangedFor(feeling = null, style = null, melody).matching.map { it.chord.key }

            assertEquals("$triad", triad.key != home.chords.single().key, triad.key in keys)
        }
    }

    @Test
    fun `어느 조에도 들지 않는 종류도 함께 들리는 멜로디를 담는 자리에 놓는다`() {
        val g = ChordProgression(Chord(PitchName(PitchLetter.G), ChordKind.MAJOR))
        val melody = HeardMelody(under = mapOf(0 to 1, 4 to 1), whole = MAJOR_SCALES.first().associateWith { 1 })

        val augmented = recommendNextChords(g, melody).first { it.chord.kind == ChordKind.AUGMENTED }.chord

        assertTrue("$augmented", augmented.pitchClasses.containsAll(melody.under.keys))
    }

    @Test
    fun `떠난 뒤에는 처음 화음으로 돌아가는 길을 맨 먼저 권한다`() {
        val home = ChordProgression(ChordKind.MAJOR)
        recommendNextChords(home).forEach { away ->
            assertEquals("$away", home.links.first().chord.key, recommendNextChords(home + away).first().chord.key)
        }
    }
}
