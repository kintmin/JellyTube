package com.kintmin.musictheory

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ChordConnectionTest {

    private fun List<Pitch>.pitchClasses() = map { it.midi % 12 }.toSet()

    private fun Set<Int>.shifted(semitones: Int) = map { (it + semitones) % 12 }.toSet()

    private fun List<Pitch>.isChord(vararg kinds: ChordKind) =
        kinds.any { kind -> (0 until 12).any { kind.pitchClasses.shifted(it) == pitchClasses() } }

    @Test
    fun `기능화성은 으뜸화음에서 떠나 딸림화음을 거쳐 돌아온다`() {
        val chords = ChordConnection.FUNCTIONAL_HARMONY.example
        val tonic = chords.first().pitchClasses()

        assertEquals(tonic, chords.last().pitchClasses())
        assertEquals(tonic.shifted(Interval.PERFECT_FIFTH.semitones), chords[chords.lastIndex - 1].pitchClasses())
    }

    @Test
    fun `반음계적 중음은 장3화음만 쓰고 이웃끼리 음 하나를 나눠 가진다`() {
        val chords = ChordConnection.CHROMATIC_MEDIANT.example

        assertTrue(chords.all { it.isChord(ChordKind.MAJOR) })
        chords.zipWithNext { before, after ->
            assertEquals(1, (before.pitchClasses() intersect after.pitchClasses()).size, "$before -> $after")
        }
    }

    @Test
    fun `네오리만 변환은 3화음 사이에서 매번 한 음만 바꾼다`() {
        val chords = ChordConnection.NEO_RIEMANNIAN.example

        assertTrue(chords.all { it.isChord(ChordKind.MAJOR, ChordKind.MINOR) })
        chords.zipWithNext { before, after ->
            assertEquals(1, before.zip(after).count { (from, to) -> from != to }, "$before -> $after")
        }
    }

    @Test
    fun `평행 이동은 4도 화음의 모양을 그대로 옮긴다`() {
        ChordConnection.PLANING.example.forEach { chord ->
            assertEquals(ChordKind.QUARTAL.voicing.map { chord.first() + it }, chord)
        }
    }

    @Test
    fun `뭉친 음은 장3화음에서 풀린다`() {
        assertTrue(ChordConnection.VOICE_LEADING.example.last().isChord(ChordKind.MAJOR))
    }

    @Test
    fun `12음 기법은 3화음 넷으로 열두 음을 한 번씩만 쓴다`() {
        val chords = ChordConnection.TWELVE_TONE.example

        assertTrue(chords.all { it.isChord(ChordKind.MAJOR, ChordKind.MINOR) })
        assertEquals((0 until 12).toList(), chords.flatten().map { it.midi % 12 }.sorted())
    }
}
