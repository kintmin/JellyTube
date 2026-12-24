package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordSubstitution
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.PitchName
import com.kintmin.musictheory.isMuddy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ChordSubstituterTest {

    private fun forEachResult(
        substitution: ChordSubstitution,
        check: (name: String, before: List<ChordVoices>, after: List<ChordVoices>) -> Unit,
    ) = POSSIBLE_VOICES.forEach { voices ->
        check(voices.name, voices.chords, voices.substitutedWith(substitution))
    }

    private fun assertDominantsBetween(substitution: ChordSubstitution, aboveNextBass: Int) =
        forEachResult(substitution) { name, before, after ->
            before.drop(1).forEachIndexed { index, next ->
                val (original, inserted) = after.drop(index * 2)
                val root = next.bass + aboveNextBass

                assertEquals(name, before[index].keys, original.keys)
                assertTrue(name, inserted.bass.isSameNoteAs(root))
                assertEquals(name, ChordKind.DOMINANT_7.pitchClasses.map { (root + it) % 12 }.toSet(), inserted.pitchClasses)
            }
        }

    @Test
    fun `부속 딸림화음은 다음 화음의 5도 위에 선다`() = assertDominantsBetween(ChordSubstitution.SECONDARY_DOMINANT, aboveNextBass = 7)

    @Test
    fun `트라이톤 대리는 다음 화음의 반음 위에 선다`() = assertDominantsBetween(ChordSubstitution.TRITONE_SUBSTITUTE, aboveNextBass = 1)

    @Test
    fun `가락은 두고 화음을 바꾸면 맨 위 음이 그대로다`() = forEachResult(ChordSubstitution.REHARMONIZATION) { name, before, after ->
        assertEquals(name, before.map { it.top }, after.map { it.top })
    }

    @Test
    fun `3도를 더 쌓으면 베이스와 맨 윗소리 사이에 7도와 9도가 는다`() = forEachResult(ChordSubstitution.EXTENSION) { name, before, after ->
        assertEquals(name, before.map { it.bass to it.top }, after.map { it.bass to it.top })
        after.forEach { chord -> assertTrue(name, 2 in chord.intervals && (10 in chord.intervals || 11 in chord.intervals)) }
    }

    @Test
    fun `반음으로 미끄러지기는 모든 성부가 반음씩 다음 화음에 닿는다`() = forEachResult(ChordSubstitution.CHROMATIC_SLIDE) { name, _, after ->
        after.zipWithNext().filter { (step, next) -> step.length < BEAT && next.source == step.source }.forEach { (step, next) ->
            assertTrue(name, step.keys.all.all { key -> next.keys.all.any { abs(it - key) <= 1 } })
        }
    }

    @Test
    fun `모양 그대로 옮기면 베이스는 화음을 따라가고 짜임은 첫 화음 그대로다`() = forEachResult(ChordSubstitution.PLANING) { name, before, after ->
        after.zip(before) { moved, original -> assertTrue(name, moved.bass.isSameNoteAs(original.bass)) }
        assertEquals(name, 1, after.map { chord -> chord.upper.map { it - chord.bass } }.distinct().size)
    }

    @Test
    fun `4도와 5도로 다시 쌓은 화음은 이웃한 음의 간격이 모두 같다`() =
        mapOf(ChordSubstitution.QUARTAL to 5, ChordSubstitution.QUINTAL to 7).forEach { (substitution, interval) ->
            forEachResult(substitution) { name, _, after ->
                after.forEach { chord -> assertEquals(name, setOf(interval), chord.upper.zipWithNext { a, b -> b - a }.toSet()) }
            }
        }

    @Test
    fun `톤 클러스터는 베이스 위에 반음씩 붙은 음을 뭉친다`() = forEachResult(ChordSubstitution.CLUSTER) { name, _, after ->
        after.forEach { chord -> assertEquals(name, setOf(1), chord.upper.zipWithNext { a, b -> b - a }.toSet()) }
    }

    @Test
    fun `장3화음에 두 조를 겹치면 페트루시카 화음이 된다`() {
        val chord = voiced(C_MAJOR).substitutedWith(ChordSubstitution.POLYTONAL).single()

        assertEquals(ChordKind.PETRUSHKA.pitchClasses, chord.pitchClasses)
    }

    /** 모양 그대로 옮기는 것은 모양을 지키는 것이 먼저라 뺀다. 반음으로 미끄러지는 사이의 짧은 화음은 뭉개질 새가 없다. */
    @Test
    fun `만들던 곡에 멜로디가 있으면 바꾼 화음도 베이스와 멜로디 사이에서 뭉개지지 않게 놓는다`() {
        val starts = listOf(ChordKind.MAJOR, ChordKind.MINOR, ChordKind.MAJOR_7, ChordKind.MINOR_7).map(::ChordProgression)
        val progressions = starts.flatMap { start -> PitchName.COMMON.map { (start + recommendNextChords(start).first()).startingOn(it) } }
        listOf(72, 67).forEach { lowest ->
            progressions.map { voicedProgressionOf(ChordSample.Linked(it), songAbove(lowest).atStart()) }.forEach { voices ->
                (ChordSubstitution.entries - ChordSubstitution.PLANING).forEach { substitution ->
                    voices.substitutedWith(substitution).forEach { chord ->
                        val name = "$lowest $substitution ${voices.name} -> ${chord.keys.all}"
                        assertTrue(name, chord.bass < chord.upper.first() && chord.top < lowest)
                        assertTrue(name, chord.length < BEAT || chord.keys.all.zipWithNext().none { (low, high) -> isMuddy(low, high) })
                    }
                }
            }
        }
    }

    @Test
    fun `중심을 지운 화음은 반음과 트라이톤을 품은 세 음이다`() = forEachResult(ChordSubstitution.ATONAL) { name, _, after ->
        after.forEach { chord -> assertTrue(name, chord.intervals == listOf(0, 1, 6) || chord.intervals == listOf(0, 5, 6)) }
    }
}
