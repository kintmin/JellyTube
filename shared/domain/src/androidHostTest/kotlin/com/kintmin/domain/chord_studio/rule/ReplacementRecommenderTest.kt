package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.HeardMelody
import com.kintmin.domain.chord_studio.model.LinkedChord
import com.kintmin.domain.chord_studio.model.ThemeFlow
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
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
            val matching = replacements.arrangedAt(progression, index, feeling, style = null).matching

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
    fun `느낌을 고르지 않아도 그 조의 화음과 다음 화음으로 풀리는 딸림7화음을 권한다`() {
        val flow = progressionOf(
            listOf(PitchLetter.C to ChordKind.MAJOR, PitchLetter.G to ChordKind.MAJOR, PitchLetter.A to ChordKind.MINOR)
                .map { (root, kind) -> chordOf(root, kind) },
        )
        val inKey = chordOf(PitchLetter.E, ChordKind.MINOR)
        val dominant = chordOf(PitchLetter.E, ChordKind.DOMINANT_7)
        val replacements = recommendReplacements(flow, index = 1).arrangedAt(flow, index = 1, feeling = null, style = null)

        assertTrue(dominant.leadsTo(flow.chords.last()))
        assertTrue(replacements.matching.map { it.chord }.containsAll(listOf(inKey, dominant)))
        assertEquals(emptyList<LinkedChord>(), replacements.others)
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
                val (matching) = replacements.arrangedAt(progression, index, feeling = null, style = null, melody)
                assertTrue("$progression $index", matching.containsAll(triads))
            }
        }
    }

    @Test
    fun `색만 바꾼 화음은 근음과 3음이 그대로고, 대신 올 화음에 다시 나오지 않는다`() = forEachPlace { progression, index, replacements ->
        val chord = progression.chords[index]
        chord.recolored.forEach { recolored ->
            assertEquals("$chord $recolored", chord.root.pitchClass, recolored.root.pitchClass)
            if (chord.kind.quality != null) assertEquals("$chord $recolored", chord.third, recolored.third)
        }

        assertTrue("$chord", chord.recolored.any { it.key == chord.key })
        assertTrue("$chord", replacements.none { link -> chord.recolored.any { it.key == link.chord.key } })
    }

    @Test
    fun `색을 바꿔도 베이스는 짚던 음을 짚고, 새 색에 없는 음이면 근음으로 돌아간다`() {
        val slash = Chord(PitchName(PitchLetter.G), ChordKind.MAJOR_7, bassInterval = Interval.MAJOR_SEVENTH)

        slash.recolored.forEach { color ->
            val expected = if (Interval.MAJOR_SEVENTH in color.kind.bassIntervals) slash.bass else slash.root
            assertEquals("$color", expected.pitchClass, color.bass.pitchClass)
        }
    }

    @Test
    fun `어느 화음 뒤에든, 어느 느낌을 골라도 앞뒤와 근음이 다른 화음을 끼울 수 있다`() = progressions.forEach { progression ->
        progression.chords.indices.forEach { index ->
            val split = checkNotNull(progression.splitting(index))
            val (previous, next) = split.chords[index] to split.chords.getOrNull(index + 2)
            val replacements = recommendReplacements(split, index + 1)
            (listOf(null) + ChordFeeling.entries).forEach { feeling ->
                val (matching, others) = replacements.arrangedAt(split, index + 1, feeling, style = null)

                assertNotNull("$progression $index $feeling", (matching + others).firstBetween(previous, next))
            }
        }
    }
}
