package com.kintmin.musictheory

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ChordTest {

    private fun chord(letter: PitchLetter, accidental: Int, kind: ChordKind) = Chord(PitchName(letter, accidental), kind)

    @Test
    fun `임시표가 더 적은 이름이 있으면 그 이름으로 부른다`() {
        mapOf(
            chord(PitchLetter.A, 1, ChordKind.MAJOR) to chord(PitchLetter.B, -1, ChordKind.MAJOR),
            chord(PitchLetter.C, -1, ChordKind.MAJOR) to chord(PitchLetter.B, 0, ChordKind.MAJOR),
            chord(PitchLetter.E, -2, ChordKind.MAJOR) to chord(PitchLetter.D, 0, ChordKind.MAJOR),
            chord(PitchLetter.D, -1, ChordKind.MINOR) to chord(PitchLetter.C, 1, ChordKind.MINOR),
        ).forEach { (chord, expected) -> assertEquals(expected, chord.simplest) }
    }

    @Test
    fun `임시표 수가 같으면 부르던 이름을 지킨다`() {
        listOf(chord(PitchLetter.F, 1, ChordKind.MAJOR), chord(PitchLetter.G, -1, ChordKind.MAJOR))
            .forEach { assertEquals(it, it.simplest) }
    }

    @Test
    fun `흰 건반에서 시작하는 화음은 임시표 없이 부른다`() {
        val naturals = PitchLetter.entries.map { PitchName(it) }
        naturals.forEach { root ->
            ChordKind.entries.forEach { kind -> assertEquals(root, Chord(root, kind).simplest.root, "$kind") }
        }
    }

    @Test
    fun `이름을 바꿔도 치는 건반은 그대로다`() {
        PitchName.COMMON.forEach { root ->
            ChordKind.entries.map { Chord(root, it) }.forEach { chord ->
                assertEquals(chord.pitchClasses, chord.simplest.pitchClasses, "$chord")
                assertTrue(chord.isEnharmonicWith(chord.simplest), "$chord")
            }
        }
    }

    @Test
    fun `치는 건반이 같아도 근음이 다르면 다른 화음이다`() {
        val onC = chord(PitchLetter.C, 0, ChordKind.AUGMENTED)
        val onE = chord(PitchLetter.E, 0, ChordKind.AUGMENTED)

        assertEquals(onC.pitchClasses, onE.pitchClasses)
        assertFalse(onC.isEnharmonicWith(onE))
    }
}
