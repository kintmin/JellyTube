package com.kintmin.musictheory

import com.kintmin.musictheory.ChordKind.AUGMENTED
import com.kintmin.musictheory.ChordKind.DIMINISHED
import com.kintmin.musictheory.ChordKind.DIMINISHED_7
import com.kintmin.musictheory.ChordKind.DOMINANT_7
import com.kintmin.musictheory.ChordKind.DOMINANT_7_SHARP_9
import com.kintmin.musictheory.ChordKind.EIGHT_NOTE_CLUSTER
import com.kintmin.musictheory.ChordKind.HALF_DIMINISHED_7
import com.kintmin.musictheory.ChordKind.MAJOR
import com.kintmin.musictheory.ChordKind.MAJOR_7
import com.kintmin.musictheory.ChordKind.MAJOR_9
import com.kintmin.musictheory.ChordKind.MINOR
import com.kintmin.musictheory.ChordKind.MINOR_11
import com.kintmin.musictheory.ChordKind.MINOR_6
import com.kintmin.musictheory.ChordKind.MINOR_7
import com.kintmin.musictheory.ChordKind.MINOR_9
import com.kintmin.musictheory.ChordKind.MINOR_MAJOR_7
import com.kintmin.musictheory.ChordKind.MYSTIC
import com.kintmin.musictheory.ChordKind.PENTATONIC_CLUSTER
import com.kintmin.musictheory.ChordKind.PETRUSHKA
import com.kintmin.musictheory.ChordKind.POLYCHORD
import com.kintmin.musictheory.ChordKind.QUARTAL
import com.kintmin.musictheory.ChordKind.QUINTAL
import com.kintmin.musictheory.ChordKind.SEMITONE_CLUSTER
import com.kintmin.musictheory.ChordKind.SIX_NINE
import com.kintmin.musictheory.ChordKind.SO_WHAT
import com.kintmin.musictheory.ChordKind.SPREAD_CLUSTER
import com.kintmin.musictheory.ChordKind.SUS_2
import com.kintmin.musictheory.ChordKind.SUS_4
import com.kintmin.musictheory.ChordKind.VIENNESE_TRICHORD
import com.kintmin.musictheory.ChordKind.WHOLE_TONE
import com.kintmin.musictheory.ChordKind.WHOLE_TONE_CLUSTER
import com.kintmin.musictheory.Interval.Companion.AUGMENTED_FOURTH
import com.kintmin.musictheory.Interval.Companion.MAJOR_THIRD
import com.kintmin.musictheory.Interval.Companion.MINOR_THIRD
import com.kintmin.musictheory.Interval.Companion.PERFECT_FIFTH
import com.kintmin.musictheory.Interval.Companion.PERFECT_FOURTH
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ChordKindTest {

    private val ChordKind.gaps: List<Interval>
        get() = voicing.zipWithNext { low, high -> Interval(high.steps - low.steps, high.semitones - low.semitones) }

    private fun Collection<Interval>.pitchClasses() = map { it.semitones % 12 }.toSet()

    private fun Set<Int>.shifted(semitones: Int) = map { (it + semitones) % 12 }.toSet()

    /** 조를 옮기거나 자리를 바꾸면 같은 화음이다. */
    private fun assertSameNotes(expected: Set<Int>, chord: ChordKind) =
        assertTrue((0 until 12).any { expected.shifted(it) == chord.pitchClasses }, "$chord")

    @Test
    fun `모든 화음은 맨 아래 음부터 높은 순서로 담긴다`() {
        ChordKind.entries.forEach { chord ->
            assertEquals(Interval.UNISON, chord.voicing.first(), "$chord")
            assertTrue(chord.gaps.all { it.semitones > 0 }, "$chord")
        }
    }

    @Test
    fun `3도로 쌓은 화음은 장3도와 단3도만으로 올라간다`() {
        listOf(
            MAJOR, MINOR, DIMINISHED, AUGMENTED,
            MAJOR_7, MINOR_7, DOMINANT_7, MINOR_MAJOR_7, HALF_DIMINISHED_7, DIMINISHED_7,
            MAJOR_9, MINOR_9, MINOR_11,
        ).forEach { chord -> assertTrue(chord.gaps.all { it == MAJOR_THIRD || it == MINOR_THIRD }, "$chord") }
    }

    @Test
    fun `쿼탈은 완전4도만 퀸탈은 완전5도만 쌓는다`() {
        assertEquals(setOf(PERFECT_FOURTH), QUARTAL.gaps.toSet())
        assertEquals(setOf(PERFECT_FIFTH), QUINTAL.gaps.toSet())
    }

    @Test
    fun `서스포와 서스투는 4도로 쌓은 화음의 자리바꿈이다`() {
        assertSameNotes(QUARTAL.pitchClasses, SUS_4)
        assertSameNotes(QUARTAL.pitchClasses, SUS_2)
    }

    @Test
    fun `쏘 왓 보이싱은 완전4도 셋 위에 장3도를 얹는다`() {
        assertEquals(listOf(PERFECT_FOURTH, PERFECT_FOURTH, PERFECT_FOURTH, MAJOR_THIRD), SO_WHAT.gaps)
    }

    @Test
    fun `트라이톤은 자리와 상관없이 짝으로 센다`() {
        assertEquals(0, MAJOR.tritoneCount)
        assertEquals(1, DOMINANT_7.tritoneCount)
        assertEquals(1, DOMINANT_7_SHARP_9.tritoneCount)
        assertEquals(1, MINOR_6.tritoneCount)
        assertEquals(2, DIMINISHED_7.tritoneCount)
        assertEquals(3, PETRUSHKA.tritoneCount)
    }

    @Test
    fun `온음음계 화음은 트라이톤 둘로만 이루어진다`() {
        assertEquals(WHOLE_TONE.voicing.size, WHOLE_TONE.tritoneCount * 2)
    }

    @Test
    fun `감3화음의 맨 아래와 맨 위는 트라이톤이다`() {
        assertEquals(6, DIMINISHED.voicing.last().semitones)
    }

    @Test
    fun `반감7화음은 트리스탄 화음과 음이 같다`() {
        val tristan = setOf(5, 11, 3, 8)

        assertSameNotes(tristan, HALF_DIMINISHED_7)
    }

    @Test
    fun `단6화음은 반감7화음의 자리바꿈이다`() {
        assertSameNotes(HALF_DIMINISHED_7.pitchClasses, MINOR_6)
    }

    @Test
    fun `단장7화음의 위쪽 세 음은 증3화음이다`() {
        assertSameNotes(MINOR_MAJOR_7.voicing.drop(1).pitchClasses(), AUGMENTED)
    }

    @Test
    fun `9도를 올린 속7화음에는 장3도와 단3도가 함께 있다`() {
        assertContains(DOMINANT_7_SHARP_9.pitchClasses, MAJOR_THIRD.semitones)
        assertContains(DOMINANT_7_SHARP_9.pitchClasses, MINOR_THIRD.semitones)
    }

    @Test
    fun `5음 음계 클러스터는 검은건반이나 식스나인과 음이 같다`() {
        val blackKeys = setOf(1, 3, 6, 8, 10)

        assertSameNotes(blackKeys, PENTATONIC_CLUSTER)
        assertEquals(SIX_NINE.pitchClasses, PENTATONIC_CLUSTER.pitchClasses)
    }

    @Test
    fun `클러스터는 이웃한 음을 빠짐없이 친다`() {
        assertEquals(setOf(2), WHOLE_TONE_CLUSTER.gaps.map { it.semitones }.toSet())
        assertEquals(setOf(1), SEMITONE_CLUSTER.gaps.map { it.semitones }.toSet())
        assertEquals(setOf(1), EIGHT_NOTE_CLUSTER.gaps.map { it.semitones }.toSet())
        assertEquals(setOf(0, 1, 2), SPREAD_CLUSTER.pitchClasses)
    }

    @Test
    fun `폴리코드는 온음 떨어진 장3화음 둘이다`() {
        assertEquals(MAJOR.pitchClasses, POLYCHORD.voicing.take(3).pitchClasses())
        assertEquals(MAJOR.pitchClasses.shifted(2), POLYCHORD.voicing.drop(3).pitchClasses())
    }

    @Test
    fun `페트루시카 화음은 트라이톤만큼 떨어진 장3화음 둘이다`() {
        assertEquals(MAJOR.pitchClasses, PETRUSHKA.voicing.take(3).pitchClasses())
        assertEquals(MAJOR.pitchClasses.shifted(6), PETRUSHKA.voicing.drop(3).pitchClasses())
    }

    @Test
    fun `신비 화음은 여러 크기의 4도만 쌓는다`() {
        assertEquals(setOf(PERFECT_FOURTH.steps), MYSTIC.gaps.map { it.steps }.toSet())
    }

    @Test
    fun `비엔나 3음은 트라이톤 위에 완전4도를 얹는다`() {
        assertEquals(listOf(AUGMENTED_FOURTH, PERFECT_FOURTH), VIENNESE_TRICHORD.gaps)
    }
}
