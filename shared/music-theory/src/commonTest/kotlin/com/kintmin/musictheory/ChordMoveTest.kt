package com.kintmin.musictheory

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private val MAJOR_SCALE = setOf(0, 2, 4, 5, 7, 9, 11)
private val LYDIAN = setOf(0, 2, 4, 6, 7, 9, 11)
private val MIXOLYDIAN = setOf(0, 2, 4, 5, 7, 9, 10)
private val NATURAL_MINOR = setOf(0, 2, 3, 5, 7, 8, 10)
private val DORIAN = setOf(0, 2, 3, 5, 7, 9, 10)
private val PHRYGIAN = setOf(0, 1, 3, 5, 7, 8, 10)

class ChordMoveTest {

    private val c = PitchName(PitchLetter.C)

    private fun Set<Int>.shifted(semitones: Int) = map { (it + semitones).mod(12) }.toSet()

    /** C 에서 [kind] 를 치고 이 길로 간 화음. */
    private fun ChordMove.after(kind: ChordKind, root: PitchName = c): Chord = nextOf(listOf(Chord(root, kind))).first()

    /** 앞 화음의 음 [from] 이 다음 화음에서 [by] 반음 움직인 자리에 있다. */
    private fun assertMoves(next: Chord, vararg steps: Pair<Int, Int>) =
        steps.forEach { (from, by) -> assertTrue((from + by).mod(12) in next.pitchClasses, "$next 에 $from 에서 $by 움직인 음이 없다") }

    @Test
    fun `장조 안에서 가는 길은 그 장음계의 음만 쓴다`() {
        listOf(
            ChordMove.DOMINANT, ChordMove.DOMINANT_SEVENTH, ChordMove.SUBDOMINANT, ChordMove.SUPERTONIC,
            ChordMove.SUPERTONIC_NINTH, ChordMove.RELATIVE_MINOR, ChordMove.MEDIANT,
        ).forEach { assertTrue(MAJOR_SCALE.containsAll(it.after(ChordKind.MAJOR).pitchClasses), "$it") }
    }

    @Test
    fun `단조 안에서 가는 길은 그 자연단음계의 음만 쓴다`() {
        listOf(
            ChordMove.RELATIVE_MAJOR, ChordMove.SUBMEDIANT_OF_MINOR, ChordMove.SUBMEDIANT_SEVENTH_OF_MINOR,
            ChordMove.SUBDOMINANT_OF_MINOR, ChordMove.MINOR_DOMINANT, ChordMove.SUBTONIC, ChordMove.SUPERTONIC_OF_MINOR,
        ).forEach { assertTrue(NATURAL_MINOR.containsAll(it.after(ChordKind.MINOR).pitchClasses), "$it") }
    }

    /** 이름이 가리키는 음계에는 들고, 그냥 장조나 단조에는 들지 않아야 그 색이 난다. */
    @Test
    fun `선법에서 온 길은 그 선법에만 있는 음을 쓴다`() {
        listOf(
            Triple(ChordMove.LYDIAN_SUPERTONIC, ChordKind.MAJOR, LYDIAN),
            Triple(ChordMove.MIXOLYDIAN_DOMINANT, ChordKind.MAJOR, MIXOLYDIAN),
            Triple(ChordMove.FLAT_SEVENTH, ChordKind.MAJOR, MIXOLYDIAN),
            Triple(ChordMove.BORROWED_SUBDOMINANT, ChordKind.MAJOR, NATURAL_MINOR),
            Triple(ChordMove.DORIAN_SUBDOMINANT, ChordKind.MINOR, DORIAN),
            Triple(ChordMove.DORIAN_NINTH, ChordKind.MINOR, DORIAN),
            Triple(ChordMove.NEAPOLITAN, ChordKind.MINOR, PHRYGIAN),
        ).forEach { (move, from, mode) ->
            val next = move.after(from).pitchClasses
            val plain = if (from == ChordKind.MAJOR) MAJOR_SCALE else NATURAL_MINOR

            assertTrue(mode.containsAll(next), "$move")
            assertFalse(plain.containsAll(next), "$move")
        }
    }

    @Test
    fun `나란한조의 화음은 음 둘을 나눠 갖는다`() {
        listOf(
            ChordMove.RELATIVE_MINOR to ChordKind.MAJOR,
            ChordMove.RELATIVE_MAJOR to ChordKind.MINOR,
        ).forEach { (move, from) -> assertEquals(2, (from.pitchClasses intersect move.after(from).pitchClasses).size, "$move") }
    }

    @Test
    fun `같은 음에서 장단만 바꾸는 길은 가운데 음만 반음 움직인다`() {
        assertEquals(setOf(4), ChordKind.MAJOR.pitchClasses - ChordMove.PARALLEL_MINOR.after(ChordKind.MAJOR).pitchClasses)
        assertEquals(setOf(3), ChordKind.MINOR.pitchClasses - ChordMove.PICARDY_THIRD.after(ChordKind.MINOR).pitchClasses)
    }

    @Test
    fun `반음계적 중음은 장3화음끼리 음 하나를 나눠 갖는다`() {
        listOf(ChordMove.CHROMATIC_MEDIANT, ChordMove.CHROMATIC_SUBMEDIANT).forEach { move ->
            val next = move.after(ChordKind.MAJOR)

            assertEquals(ChordKind.MAJOR, next.kind)
            assertEquals(1, (ChordKind.MAJOR.pitchClasses intersect next.pitchClasses).size, "$move")
        }
    }

    @Test
    fun `헥사토닉 폴은 겹치는 음이 없고 합치면 반음과 단3도가 번갈아 나온다`() {
        listOf(
            ChordMove.HEXATONIC_POLE_OF_MAJOR to ChordKind.MAJOR,
            ChordMove.HEXATONIC_POLE_OF_MINOR to ChordKind.MINOR,
        ).forEach { (move, from) ->
            assertEquals(setOf(0, 3, 4, 7, 8, 11), from.pitchClasses + move.after(from).pitchClasses, "$move")
        }
    }

    @Test
    fun `트라이톤 이동은 반 옥타브 떨어진 장3화음으로 가서 겹치는 음이 없다`() {
        val next = ChordMove.TRITONE_SHIFT.after(ChordKind.MAJOR)

        assertEquals(6, next.root.pitchClass)
        assertTrue((ChordKind.MAJOR.pitchClasses intersect next.pitchClasses).isEmpty())
    }

    @Test
    fun `타른헬름은 장3도 아래의 단3화음으로 간다`() {
        assertEquals((-4).mod(12), ChordMove.TARNHELM.after(ChordKind.MINOR).root.pitchClass)
        assertEquals(ChordKind.MINOR, ChordMove.TARNHELM.after(ChordKind.MINOR).kind)
    }

    @Test
    fun `블루스의 4도 화음은 으뜸음의 단3도를 품는다`() {
        assertTrue(3 in ChordMove.BLUES_SUBDOMINANT.after(ChordKind.MAJOR).pitchClasses)
    }

    /** C7 의 미와 시♭, Cdim 의 도와 솔♭ 이 트라이톤이다. */
    @Test
    fun `트라이톤은 두 음이 반음씩 움직여 풀린다`() {
        assertMoves(ChordMove.AUTHENTIC_CADENCE.after(ChordKind.DOMINANT_7), 4 to 1, 10 to -1)
        assertMoves(ChordMove.TRITONE_SUBSTITUTION.after(ChordKind.DOMINANT_7), 4 to -1, 10 to 1)
        assertMoves(ChordMove.LEADING_TONE_TO_MAJOR.after(ChordKind.DIMINISHED), 0 to 1, 6 to -1)
    }

    @Test
    fun `이끎음은 단조에서도 으뜸음으로 올라간다`() {
        assertMoves(ChordMove.MINOR_AUTHENTIC_CADENCE.after(ChordKind.DOMINANT_7), 4 to 1)
        assertMoves(ChordMove.LEADING_TONE_TO_MINOR.after(ChordKind.DIMINISHED), 0 to 1)
    }

    @Test
    fun `거짓마침은 바른마침이 갈 화음과 음 둘을 나눠 가진 다른 화음에 닿는다`() {
        listOf(
            ChordMove.DECEPTIVE_CADENCE to ChordMove.AUTHENTIC_CADENCE,
            ChordMove.MINOR_DECEPTIVE_CADENCE to ChordMove.MINOR_AUTHENTIC_CADENCE,
        ).forEach { (deceptive, authentic) ->
            val expected = authentic.after(ChordKind.DOMINANT_7)
            val actual = deceptive.after(ChordKind.DOMINANT_7)

            val key = (if (expected.kind == ChordKind.MAJOR) MAJOR_SCALE else NATURAL_MINOR).shifted(expected.root.pitchClass)
            assertEquals(2, (expected.pitchClasses intersect actual.pitchClasses).size, "$deceptive")
            assertTrue(key.containsAll(actual.pitchClasses), "$deceptive")
        }
    }

    @Test
    fun `속7화음이 5도씩 돌면 이끎음이 다음 화음의 7도로 내려간다`() {
        val next = ChordMove.DOMINANT_CYCLE.after(ChordKind.DOMINANT_7)

        assertMoves(next, 4 to -1)
        assertEquals((4 - 1).mod(12), (next.root.pitchClass + 10).mod(12))
    }

    @Test
    fun `단화음을 2도로 보고 딸림7화음으로 가면 근음과 3도가 남고, 그 5도 아래가 두 화음을 모두 품는 장조의 으뜸화음이다`() {
        listOf(ChordKind.MINOR, ChordKind.MINOR_7, ChordKind.MINOR_9).forEach { kind ->
            val dominant = ChordMove.TWO_FIVE.after(kind)
            val tonic = ChordMove.AUTHENTIC_CADENCE.nextOf(listOf(dominant)).single()

            assertMoves(dominant, 0 to 0, 3 to 0)
            assertTrue(MAJOR_SCALE.shifted(tonic.root.pitchClass).containsAll(kind.pitchClasses + dominant.pitchClasses), "$kind")
        }
    }

    @Test
    fun `단조의 2도에서 딸림7화음으로 가면 그 5도 아래가 으뜸화음이다`() {
        val dominant = ChordMove.MINOR_TWO_FIVE.after(ChordKind.HALF_DIMINISHED_7)
        val tonic = ChordMove.MINOR_AUTHENTIC_CADENCE.nextOf(listOf(dominant)).single()

        assertTrue(NATURAL_MINOR.shifted(tonic.root.pitchClass).containsAll(ChordKind.HALF_DIMINISHED_7.pitchClasses))
    }

    @Test
    fun `증3화음은 음 하나를 두고 나머지를 반음 올리거나 음 하나만 반음 올려 풀린다`() {
        assertMoves(ChordMove.AUGMENTED_RESOLUTION.after(ChordKind.AUGMENTED), 0 to 0, 4 to 1, 8 to 1)
        assertMoves(ChordMove.AUGMENTED_TO_MINOR.after(ChordKind.AUGMENTED), 0 to 0, 4 to 0, 8 to 1)
    }

    /** 라♭ 과 파♯ 이 양쪽에서 솔로 모인다. */
    @Test
    fun `증6화음은 증6도로 벌어진 두 음이 바깥으로 한 번 더 벌어져 풀린다`() {
        val aFlat = PitchName(PitchLetter.A, accidental = -1)
        val sixth = Chord(aFlat, ChordKind.WHOLE_TONE)
        val next = ChordMove.AUGMENTED_SIXTH_RESOLUTION.after(ChordKind.WHOLE_TONE, root = aFlat)

        assertEquals(setOf(8, 0, 2, 6), sixth.pitchClasses)
        assertEquals(Chord(PitchName(PitchLetter.G), ChordKind.MAJOR), next)
    }

    @Test
    fun `트리스탄 화음 다음에는 악보대로 E 속7화음이 온다`() {
        assertEquals(
            Chord(PitchName(PitchLetter.E), ChordKind.DOMINANT_7),
            ChordMove.TRISTAN_PROGRESSION.after(ChordKind.TRISTAN, root = PitchName(PitchLetter.F)),
        )
    }

    @Test
    fun `계류음은 4도가 반음 내려 3도로 풀리고 다른 음은 그대로다`() {
        listOf(
            ChordMove.SUSPENSION_RESOLUTION to ChordKind.SUS_4,
            ChordMove.DOMINANT_SUSPENSION_RESOLUTION to ChordKind.DOMINANT_7_SUS_4,
        ).forEach { (move, from) -> assertEquals(from.pitchClasses - 5 + 4, move.after(from).pitchClasses, "$move") }
    }

    @Test
    fun `단버금딸림화음에서는 처음의 장화음으로 돌아가 맺는다`() {
        val tonic = Chord(c, ChordKind.MAJOR)
        val minorFourth = ChordMove.BORROWED_SUBDOMINANT.nextOf(listOf(tonic)).single()

        assertEquals(listOf(tonic), ChordMove.MINOR_PLAGAL_RETURN.nextOf(listOf(tonic, minorFourth)))
        assertEquals(emptyList(), ChordMove.MINOR_PLAGAL_RETURN.nextOf(listOf(Chord(c, ChordKind.MINOR), minorFourth)))
        assertEquals(emptyList(), ChordMove.MINOR_PLAGAL_RETURN.nextOf(listOf(tonic, Chord(c, ChordKind.MINOR))))
    }

    @Test
    fun `처음 화음에 있을 때는 돌아갈 길이 없다`() {
        val first = Chord(c, ChordKind.MAJOR)
        val second = ChordMove.SUBDOMINANT.nextOf(listOf(first)).single()

        assertEquals(emptyList(), ChordMove.RETURN.nextOf(listOf(first)))
        assertEquals(listOf(first), ChordMove.RETURN.nextOf(listOf(first, second)))
        assertEquals(emptyList(), ChordMove.RETURN.nextOf(listOf(first, second, first)))
    }

    @Test
    fun `어디에 가 있든 처음 화음의 딸림7화음을 거치면 바른마침으로 돌아온다`() {
        listOf(
            ChordKind.MAJOR to ChordMove.AUTHENTIC_CADENCE,
            ChordKind.MINOR to ChordMove.MINOR_AUTHENTIC_CADENCE,
        ).forEach { (kind, cadence) ->
            val first = Chord(c, kind)
            val away = ChordMove.PLANING_DOWN.nextOf(listOf(first)).single()
            val dominant = ChordMove.HOME_DOMINANT.nextOf(listOf(first, away)).single()

            assertEquals(listOf(first), cadence.nextOf(listOf(first, away, dominant)), "$kind")
            assertEquals(emptyList(), ChordMove.HOME_DOMINANT.nextOf(listOf(first, dominant)), "$kind")
        }
    }

    @Test
    fun `평행 이동은 어떤 화음이든 모양을 그대로 옮긴다`() {
        ChordKind.entries.forEach { kind ->
            assertEquals(kind.pitchClasses.shifted(2), ChordMove.PLANING_UP.after(kind).pitchClasses, "$kind")
            assertEquals(kind.pitchClasses.shifted(-1), ChordMove.PLANING_DOWN.after(kind).pitchClasses, "$kind")
        }
    }

    @Test
    fun `장3화음을 품은 화음은 그 장3화음이 가장 가깝다`() {
        listOf(ChordKind.POLYCHORD, ChordKind.PETRUSHKA, ChordKind.ELEKTRA, ChordKind.OVERTONE).forEach { kind ->
            assertTrue(kind.pitchClasses.containsAll(ChordMove.NEAREST_MAJOR.after(kind).pitchClasses), "$kind")
        }
    }

    @Test
    fun `12음의 길은 앞에서 쓴 음을 다시 쓰지 않는다`() {
        ChordKind.entries.forEach { kind ->
            ChordMove.TWELVE_TONE.nextOf(listOf(Chord(c, kind))).forEach { next ->
                assertTrue((kind.pitchClasses intersect next.pitchClasses).isEmpty(), "$kind $next")
            }
        }
    }

    @Test
    fun `3화음에서 12음의 길을 끝까지 따라가면 열두 음을 한 번씩 쓴다`() {
        listOf(ChordKind.MAJOR, ChordKind.MINOR).forEach { kind ->
            val chords = generateSequence(listOf(Chord(c, kind))) { chords ->
                ChordMove.TWELVE_TONE.nextOf(chords).firstOrNull()?.let { chords + it }
            }.last()

            assertEquals((0 until 12).toList(), chords.flatMap { it.pitchClasses }.sorted(), "$kind")
        }
    }
}
