package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSubstitution
import com.kintmin.domain.chord_studio.model.HeardMelody
import com.kintmin.domain.chord_studio.model.LinkedChord
import com.kintmin.domain.chord_studio.model.ThemeFlow
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.ChordMove
import com.kintmin.musictheory.Interval
import com.kintmin.musictheory.PitchLetter
import com.kintmin.musictheory.PitchName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReplacementRecommenderTest {

    private val Chord.key get() = root.pitchClass to kind

    /** 근음에서 3음까지의 반음 수. 샤프9음은 단3도와 건반이 같아 장3도부터 본다. */
    private val Chord.third get() = listOf(4, 3).firstOrNull { (root.pitchClass + it) % 12 in pitchClasses }

    private fun chordOf(root: PitchLetter, kind: ChordKind) = Chord(PitchName(root), kind)

    private val progressions: List<ChordProgression> =
        ThemeFlow.entries.map { it.progression } + POSSIBLE_PROGRESSIONS.filterIndexed { index, _ -> index % 7 == 1 }

    private fun forEachPlace(check: (progression: ChordProgression, index: Int, replacements: List<LinkedChord>) -> Unit) =
        progressions.forEach { progression ->
            progression.chords.indices.forEach { check(progression, it, recommendReplacements(progression, it)) }
        }

    @Test
    fun `어느 자리에든 지금 화음과 다른 화음을 하나씩만 권한다`() = forEachPlace { progression, index, replacements ->
        val keys = replacements.map { it.chord.key }

        assertTrue("$progression $index", keys.isNotEmpty() && progression.chords[index].key !in keys)
        assertEquals("$progression $index", keys.distinct(), keys)
    }

    @Test
    fun `넘어가는 길의 이름은 바꾼 뒤와 같고, 이름이 없으면 앞 화음에 없던 음이 울린다`() = forEachPlace { progression, index, replacements ->
        val previous = progression.chords.getOrNull(index - 1)?.pitchClasses.orEmpty()
        replacements.forEach { link ->
            assertEquals("$progression $index", link.move, progression.replacing(index, link.chord).links[index].move)
            assertTrue("$progression $index ${link.chord}", link.move != null || !previous.containsAll(link.chord.pitchClasses))
        }
    }

    @Test
    fun `앞 화음이 없는 자리에서도, 어느 느낌을 골라도 고르지 않아도 권할 화음이 있다`() = forEachPlace { progression, index, replacements ->
        (listOf(null) + ChordFeeling.entries).forEach { feeling ->
            val matching = replacements.arrangedAt(progression, index, feeling).matching

            assertTrue("$progression $index $feeling", matching.isNotEmpty())
        }
    }

    @Test
    fun `다음 화음까지 이어지는 것을 앞에 권한다`() = forEachPlace { progression, index, replacements ->
        val next = progression.chords.getOrNull(index + 1) ?: return@forEachPlace
        val leads = replacements.map { it.chord.leadsTo(next) }

        assertEquals("$progression $index", leads.sortedDescending(), leads)
    }

    @Test
    fun `느낌을 고르지 않아도 그 조의 화음을 권한다`() {
        val replacements = recommendReplacements(cToAMinor, index = 1).arrangedAt(cToAMinor, index = 1, feeling = null)

        assertTrue(chordOf(PitchLetter.E, ChordKind.MINOR) in replacements.matching.map { it.chord })
        assertEquals(emptyList<LinkedChord>(), replacements.others)
    }

    private val cToAMinor = progressionOf(
        listOf(PitchLetter.C to ChordKind.MAJOR, PitchLetter.G to ChordKind.MAJOR, PitchLetter.A to ChordKind.MINOR)
            .map { (root, kind) -> chordOf(root, kind) },
    )

    @Test
    fun `다음 화음으로 끌고 가는 화음은 그 5도 위와 반음 위에 선 속7화음이고, 바꿔 놓으면 다음 화음에 풀리는 이름이 붙는다`() {
        val (dominant, tritone) = listOf(ChordSubstitution.SECONDARY_DOMINANT, ChordSubstitution.TRITONE_SUBSTITUTE)
            .map { cToAMinor.approachesAt(1).getValue(it).chord }

        assertEquals(chordOf(PitchLetter.E, ChordKind.DOMINANT_7), dominant)
        assertEquals(Chord(PitchName(PitchLetter.B, accidental = -1), ChordKind.DOMINANT_7), tritone)
        assertEquals(ChordMove.MINOR_AUTHENTIC_CADENCE, cToAMinor.replacing(1, dominant).links.last().move)
    }

    @Test
    fun `다음 화음으로 끌고 가는 화음은 지금 화음이나 앞 화음과 다를 때만, 풀릴 수 있는 화음 앞에서만 권한다`() = progressions.forEach { progression ->
        progression.chords.indices.forEach { index ->
            val next = progression.chords.getOrNull(index + 1)
            val approaches = progression.approachesAt(index).values.map { it.chord }

            if (next == null || next.kind.isDefinedByShape) assertEquals("$progression $index", emptyList<Chord>(), approaches)
            (listOf(progression.chords[index]) + listOfNotNull(progression.chords.getOrNull(index - 1))).forEach { sounding ->
                assertTrue("$progression $index", approaches.none { it.isEnharmonicWith(sounding) })
            }
        }
    }

    @Test
    fun `다음 화음으로 끌고 가는 화음은 그 자리에 올 다른 화음으로 한 번 더 권하지 않는다`() = forEachPlace { progression, index, replacements ->
        val approaches = progression.approachesAt(index).values.map { it.chord }

        assertTrue("$progression $index", replacements.none { link -> approaches.any { it.isEnharmonicWith(link.chord) } })
    }

    @Test
    fun `멜로디에 어울리는 것을 가장 앞에 권한다`() {
        val melody = chordOf(PitchLetter.F, ChordKind.MAJOR).pitchClasses.associateWith { 1 }.let { HeardMelody(under = it, whole = it) }
        progressions.forEach { progression ->
            progression.chords.indices.forEach { index ->
                val replacements = recommendReplacements(progression, index, melody)
                val suits = replacements.map { it.chord.suits(melody) }
                val triads = replacements.filter { it.chord.kind == ChordKind.MAJOR && it.chord.suits(melody) }

                assertTrue("$progression $index", suits.first())
                assertEquals("$progression $index", suits.sortedDescending(), suits)
                val (matching) = replacements.arrangedAt(progression, index, feeling = null, melody)
                assertTrue("$progression $index", matching.containsAll(triads))
            }
        }
    }

    @Test
    fun `근음과 3음은 두고 얹은 음만 바꾼 화음도, 앞 화음에 없던 음이 울리면 느낌을 고르지 않아도 권한다`() =
        forEachPlace { progression, index, replacements ->
            val chord = progression.chords[index]
            chord.recolored.forEach { recolored ->
                assertEquals("$chord $recolored", chord.root.pitchClass, recolored.root.pitchClass)
                if (chord.kind.quality != null) assertEquals("$chord $recolored", chord.third, recolored.third)
            }

            val previous = progression.chords.getOrNull(index - 1)?.pitchClasses.orEmpty()
            val elsewhere = progression.approachesAt(index).values.map { it.chord.key } + chord.key
            val expected = chord.recolored.filterNot { it.key in elsewhere || previous.containsAll(it.pitchClasses) }.map { it.key }
            val shown = replacements.arrangedAt(progression, index, feeling = null).matching.map { it.chord.key }
            assertTrue("$progression $index ${expected - shown.toSet()}", shown.containsAll(expected))
        }

    @Test
    fun `얹은 음만 바꿔도 베이스는 짚던 음을 짚고, 새 화음에 없는 음이면 근음으로 돌아간다`() {
        val slash = Chord(PitchName(PitchLetter.G), ChordKind.MAJOR_7, bassInterval = Interval.MAJOR_SEVENTH)

        val recolored = recommendReplacements(ChordProgression(slash), index = 0).map { it.chord }.filter { it.root == slash.root }
        slash.recolored.forEach { expected ->
            val bass = if (Interval.MAJOR_SEVENTH in expected.kind.bassIntervals) slash.bass else slash.root
            assertEquals("$expected", bass.pitchClass, expected.bass.pitchClass)
            if (expected.kind != slash.kind) assertTrue("$expected", expected in recolored)
        }
    }

    @Test
    fun `어느 화음 뒤에든, 어느 느낌을 골라도 앞뒤와 근음이 다른 화음을 끼울 수 있다`() = progressions.forEach { progression ->
        progression.chords.indices.forEach { index ->
            val split = checkNotNull(progression.splitting(index))
            val (previous, next) = split.chords[index] to split.chords.getOrNull(index + 2)
            val replacements = recommendReplacements(split, index + 1)
            (listOf(null) + ChordFeeling.entries).forEach { feeling ->
                val (matching, others) = replacements.arrangedAt(split, index + 1, feeling)

                assertNotNull("$progression $index $feeling", (matching + others).firstBetween(previous, next))
            }
        }
    }
}
