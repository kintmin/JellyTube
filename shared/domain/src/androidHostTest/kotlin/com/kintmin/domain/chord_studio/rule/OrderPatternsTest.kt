package com.kintmin.domain.chord_studio.rule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderPatternsTest {

    private val voices = voiced(C_MAJOR, F_MINOR)

    /** 역행을 다시 뒤집으면 원래 가락이다. */
    private val line = voices.retrograde().notes.keys.reversed()

    @Test
    fun `역행은 뒤의 화음부터 짚으며 가락을 거꾸로 간다`() {
        assertEquals(C_MAJOR + F_MINOR, line)
        assertEquals(listOf(1, 0), voices.retrograde().cues.map { it.chordIndex })
    }

    @Test
    fun `반행은 오른 만큼 내리고 내린 만큼 오른다`() = POSSIBLE_VOICES.forEach { voices ->
        val steps = voices.retrograde().notes.keys.reversed().zipWithNext { a, b -> b - a }
        val mirrored = voices.melodicInversion().notes.keys.zipWithNext { a, b -> b - a }

        assertEquals("${voices.chords.map { it.keys }}", steps.map { -it }, mirrored)
    }

    @Test
    fun `확대는 축소보다 네 배 느리게 같은 가락을 친다`() {
        val slow = voices.augmentation().notes
        val fast = voices.diminution().notes.take(line.size)

        assertEquals(line, slow.keys)
        assertEquals(line, fast.keys)
        assertEquals(slow.map { it.startTick to it.lengthTick }, fast.map { it.startTick * 4 to it.lengthTick * 4 })
    }

    @Test
    fun `모방 진행은 같은 가락을 높이만 옮겨 한 번 더 친다`() = POSSIBLE_VOICES.forEach { voices ->
        val keys = voices.sequence().notes.keys
        val (first, second) = keys.chunked(keys.size / 2)
        val shifts = first.zip(second) { a, b -> b - a }.toSet()

        assertTrue("${voices.chords.map { it.keys }} $shifts", shifts.size == 1 && 0 !in shifts)
    }

    @Test
    fun `동기 분할은 가락의 앞부분만 떼어 되풀이한다`() {
        val keys = voiced(C_MAJOR).fragmentation().notes.keys

        assertEquals(C_MAJOR + C_MAJOR.take(2) + C_MAJOR.take(2), keys)
    }

    @Test
    fun `샤콘은 같은 저음을 되풀이하며 갈수록 촘촘해진다`() {
        val chords = listOf(C_MAJOR, F_MINOR)
        val phrase = voiced(C_MAJOR, F_MINOR).chaconne()
        val rounds = (0..2).map { phrase.part(it, chords.size * 3 * BEAT) }

        assertEquals(1, rounds.map { round -> round.filter { it.midi < 48 }.map { it.startTick to it.midi } }.distinct().size)
        rounds.zipWithNext { before, after -> assertTrue(before.starts.size < after.starts.size) }
    }
}
