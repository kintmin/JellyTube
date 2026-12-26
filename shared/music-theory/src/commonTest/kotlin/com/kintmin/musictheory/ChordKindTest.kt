package com.kintmin.musictheory

import com.kintmin.musictheory.ChordKind.AUGMENTED
import com.kintmin.musictheory.ChordKind.AUGURS
import com.kintmin.musictheory.ChordKind.BRIDGE
import com.kintmin.musictheory.ChordKind.CHAOS
import com.kintmin.musictheory.ChordKind.DIMINISHED
import com.kintmin.musictheory.ChordKind.DIMINISHED_7
import com.kintmin.musictheory.ChordKind.DOMINANT_7
import com.kintmin.musictheory.ChordKind.DOMINANT_7_SHARP_9
import com.kintmin.musictheory.ChordKind.DOMINANT_7_SUS_4
import com.kintmin.musictheory.ChordKind.DOMINANT_9
import com.kintmin.musictheory.ChordKind.DOMINANT_9_SUS_4
import com.kintmin.musictheory.ChordKind.DREAM
import com.kintmin.musictheory.ChordKind.EIGHT_NOTE_CLUSTER
import com.kintmin.musictheory.ChordKind.ELEKTRA
import com.kintmin.musictheory.ChordKind.FARBEN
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
import com.kintmin.musictheory.ChordKind.MINOR_MAJOR_9
import com.kintmin.musictheory.ChordKind.MYSTIC
import com.kintmin.musictheory.ChordKind.OVERTONE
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
import com.kintmin.musictheory.ChordKind.TRISTAN
import com.kintmin.musictheory.ChordKind.VIENNESE_TRICHORD
import com.kintmin.musictheory.ChordKind.WHOLE_TONE
import com.kintmin.musictheory.ChordKind.WHOLE_TONE_ALL
import com.kintmin.musictheory.ChordKind.WHOLE_TONE_CLUSTER
import com.kintmin.musictheory.Interval.Companion.AUGMENTED_FOURTH
import com.kintmin.musictheory.Interval.Companion.MAJOR_THIRD
import com.kintmin.musictheory.Interval.Companion.MINOR_THIRD
import com.kintmin.musictheory.Interval.Companion.PERFECT_FIFTH
import com.kintmin.musictheory.Interval.Companion.PERFECT_FOURTH
import com.kintmin.musictheory.PitchLetter.A
import com.kintmin.musictheory.PitchLetter.B
import com.kintmin.musictheory.PitchLetter.C
import com.kintmin.musictheory.PitchLetter.D
import com.kintmin.musictheory.PitchLetter.E
import com.kintmin.musictheory.PitchLetter.F
import com.kintmin.musictheory.PitchLetter.G
import kotlin.math.log2
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val FLAT = -1
private const val SHARP = 1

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
            MAJOR_9, MINOR_9, DOMINANT_9, MINOR_MAJOR_9, MINOR_11,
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
    fun `온음음계 화음은 트라이톤으로만 이루어진다`() {
        listOf(WHOLE_TONE, WHOLE_TONE_ALL).forEach { assertEquals(it.voicing.size, it.tritoneCount * 2, "$it") }
    }

    @Test
    fun `속7화음의 3도를 4도로 바꾸면 트라이톤이 사라진다`() {
        assertEquals(0, DOMINANT_7_SUS_4.tritoneCount)
        assertEquals(0, DOMINANT_9_SUS_4.tritoneCount)
    }

    @Test
    fun `감3화음의 맨 아래와 맨 위는 트라이톤이다`() {
        assertEquals(6, DIMINISHED.voicing.last().semitones)
    }

    /** 이름이 붙은 화음은 그것이 나온 악보의 음과 이름까지 같아야 한다. */
    @Test
    fun `작품에서 온 화음은 악보에 적힌 음 그대로다`() {
        mapOf(
            TRISTAN to listOf(Pitch(F, 3), Pitch(B, 3), Pitch(D, 4, SHARP), Pitch(G, 4, SHARP)),
            ELEKTRA to listOf(Pitch(E, 3), Pitch(B, 3), Pitch(C, 4, SHARP), Pitch(E, 4, SHARP), Pitch(G, 4, SHARP)),
            FARBEN to listOf(Pitch(C, 3), Pitch(G, 3, SHARP), Pitch(B, 3), Pitch(E, 4), Pitch(A, 4)),
            DREAM to listOf(Pitch(G, 4), Pitch(C, 5), Pitch(C, 5, SHARP), Pitch(D, 5)),
            CHAOS to listOf(
                Pitch(D, 4), Pitch(E, 4), Pitch(F, 4), Pitch(G, 4), Pitch(A, 4), Pitch(B, 4, FLAT), Pitch(C, 5, SHARP),
            ),
        ).forEach { (chord, score) -> assertEquals(score, chord.voicing.map { score.first() + it }, "$chord") }
    }

    @Test
    fun `반감7화음은 트리스탄 화음과 음이 같다`() = assertSameNotes(TRISTAN.pitchClasses, HALF_DIMINISHED_7)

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
    fun `음이 같은 두 화음은 적어도 하나가 모양으로 갈린다`() {
        ChordKind.entries.groupBy { it.pitchClasses }.values.forEach { same ->
            assertTrue(same.count { !it.isDefinedByShape } <= 1, "$same")
        }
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
    fun `엘렉트라 화음은 단3도만큼 떨어진 장3화음 둘이 한 음을 나눠 갖는다`() {
        assertEquals(MAJOR.pitchClasses + MAJOR.pitchClasses.shifted(9), ELEKTRA.pitchClasses)
    }

    @Test
    fun `봄의 제전 화음은 장3화음 위에 장7도 위의 속7화음을 얹는다`() {
        assertEquals(MAJOR.pitchClasses, AUGURS.voicing.take(4).pitchClasses())
        assertEquals(DOMINANT_7.pitchClasses.shifted(11), AUGURS.voicing.drop(4).pitchClasses())
    }

    @Test
    fun `브리지 화음은 단3화음 위에 온음 위의 장3화음을 얹는다`() {
        assertEquals(MINOR.pitchClasses, BRIDGE.voicing.take(3).pitchClasses())
        assertEquals(MAJOR.pitchClasses.shifted(2), BRIDGE.voicing.drop(3).pitchClasses())
    }

    @Test
    fun `배음 화음은 맨 아래 음의 배음을 가장 가까운 건반으로 옮긴 것이다`() {
        val harmonics = listOf(1, 2, 3, 4, 5, 6, 7, 9)

        assertEquals(harmonics.map { (log2(it.toDouble()) * 12).roundToInt() }, OVERTONE.voicing.map { it.semitones })
    }

    @Test
    fun `신비 화음은 여러 크기의 4도만 쌓는다`() {
        assertEquals(setOf(PERFECT_FOURTH.steps), MYSTIC.gaps.map { it.steps }.toSet())
    }

    @Test
    fun `화음의 바탕은 위에 무엇을 더 얹어도 바뀌지 않는다`() {
        mapOf(
            ChordQuality.MAJOR to listOf(MAJOR, MAJOR_7, MAJOR_9, SIX_NINE, ChordKind.MAJOR_7_SHARP_11),
            ChordQuality.MINOR to listOf(MINOR, MINOR_6, MINOR_7, MINOR_MAJOR_7, MINOR_11),
            ChordQuality.DOMINANT to listOf(DOMINANT_7, DOMINANT_7_SHARP_9, ChordKind.DOMINANT_7_FLAT_13, ChordKind.DOMINANT_13),
            ChordQuality.DIMINISHED to listOf(DIMINISHED, HALF_DIMINISHED_7, DIMINISHED_7),
            ChordQuality.AUGMENTED to listOf(AUGMENTED),
        ).forEach { (quality, kinds) -> kinds.forEach { assertEquals(quality, it.quality, "$it") } }
    }

    @Test
    fun `3도로 쌓지 않은 화음만 바탕이 없다`() {
        ChordKind.entries.forEach { assertEquals(it.stack == ChordStack.THIRDS, it.quality != null, "$it") }
    }

    @Test
    fun `비엔나 3음은 트라이톤 위에 완전4도를 얹는다`() {
        assertEquals(listOf(AUGMENTED_FOURTH, PERFECT_FOURTH), VIENNESE_TRICHORD.gaps)
    }
}
