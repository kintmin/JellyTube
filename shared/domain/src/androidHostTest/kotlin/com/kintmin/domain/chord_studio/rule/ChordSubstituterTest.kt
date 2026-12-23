package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordSubstitution
import com.kintmin.musictheory.ChordKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ChordSubstituterTest {

    private fun forEachResult(
        substitution: ChordSubstitution,
        check: (name: String, before: List<ChordVoices>, after: List<ChordVoices>) -> Unit,
    ) = POSSIBLE_VOICES.forEach { voices ->
        check("${voices.chords.map { it.keys }}", voices.chords, voices.substitutedWith(substitution))
    }

    private fun assertDominantsBetween(substitution: ChordSubstitution, aboveNextBass: Int) =
        forEachResult(substitution) { name, before, after ->
            before.drop(1).forEachIndexed { index, next ->
                val inserted = after[index * 2 + 1]
                val root = next.bass + aboveNextBass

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
    fun `3도를 더 쌓으면 7도와 9도가 늘고 저음은 그대로다`() = forEachResult(ChordSubstitution.EXTENSION) { name, before, after ->
        assertEquals(name, before.map { it.bass }, after.map { it.bass })
        after.forEach { chord -> assertTrue(name, 2 in chord.intervals && (10 in chord.intervals || 11 in chord.intervals)) }
    }

    @Test
    fun `반음으로 미끄러지기는 모든 성부가 반음씩 다음 화음에 닿는다`() = forEachResult(ChordSubstitution.CHROMATIC_SLIDE) { name, _, after ->
        after.zipWithNext().filter { (step, next) -> step.length < BEAT && next.source == step.source }.forEach { (step, next) ->
            assertTrue(name, step.keys.all { key -> next.keys.any { abs(it - key) <= 1 } })
        }
    }

    @Test
    fun `모양 그대로 옮기면 저음은 화음을 따라가고 짜임은 첫 화음 그대로다`() = forEachResult(ChordSubstitution.PLANING) { name, before, after ->
        after.zip(before) { moved, original -> assertTrue(name, moved.bass.isSameNoteAs(original.bass)) }
        assertEquals(name, 1, after.map { chord -> chord.keys.map { it - chord.keys.first() } }.distinct().size)
    }

    @Test
    fun `4도와 5도로 다시 쌓은 화음은 이웃한 음의 간격이 모두 같다`() =
        mapOf(ChordSubstitution.QUARTAL to 5, ChordSubstitution.QUINTAL to 7).forEach { (substitution, interval) ->
            forEachResult(substitution) { name, _, after ->
                after.forEach { chord -> assertEquals(name, setOf(interval), chord.keys.zipWithNext { a, b -> b - a }.toSet()) }
            }
        }

    @Test
    fun `톤 클러스터는 저음 위에 반음씩 붙은 음을 뭉친다`() = forEachResult(ChordSubstitution.CLUSTER) { name, _, after ->
        after.forEach { chord -> assertEquals(name, setOf(1), chord.upper.zipWithNext { a, b -> b - a }.toSet()) }
    }

    @Test
    fun `장3화음에 두 조를 겹치면 페트루시카 화음이 된다`() {
        val chord = voiced(C_MAJOR).substitutedWith(ChordSubstitution.POLYTONAL).single()

        assertEquals(ChordKind.PETRUSHKA.pitchClasses, chord.pitchClasses)
    }

    @Test
    fun `중심을 지운 화음은 반음과 트라이톤을 품은 세 음이다`() = forEachResult(ChordSubstitution.ATONAL) { name, _, after ->
        after.forEach { chord -> assertTrue(name, chord.intervals == listOf(0, 1, 6) || chord.intervals == listOf(0, 5, 6)) }
    }
}
