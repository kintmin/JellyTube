package com.kintmin.domain.chord_studio.rule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderPatternsTest {

    private val voices = voiced(C_MAJOR, F_MINOR)

    /** 확대는 길이만 늘리므로 원래 가락의 음을 그 차례로 친다. */
    private val line = voices.augmentation()

    @Test
    fun `역행은 뒤의 화음부터 짚으며 가락과 베이스를 거꾸로 간다`() {
        assertEquals(line.upper.keys.reversed(), voices.retrograde().upper.keys)
        assertEquals(line.bass.keys.reversed(), voices.retrograde().bass.keys)
        assertEquals(listOf(1, 0), voices.retrograde().cues.map { it.chordIndex })
    }

    @Test
    fun `반행은 오른 만큼 내리고 내린 만큼 오른다`() = POSSIBLE_VOICES.forEach { voices ->
        val steps = voices.augmentation().upper.keys.zipWithNext { a, b -> b - a }
        val mirrored = voices.melodicInversion().notes.keys.zipWithNext { a, b -> b - a }

        assertEquals(voices.name, steps.map { -it }, mirrored)
    }

    @Test
    fun `확대는 축소보다 네 배 느리게 같은 가락을 친다`() {
        val fast = voices.diminution()

        listOf(line.upper to fast.upper, line.bass to fast.bass).forEach { (slowNotes, fastNotes) ->
            val slowed = fastNotes.take(slowNotes.size).map { it.copy(startTick = it.startTick * 4, lengthTick = it.lengthTick * 4) }
            assertEquals(slowNotes, slowed)
        }
    }

    @Test
    fun `모방 진행은 같은 가락을 높이만 옮겨 한 번 더 친다`() = POSSIBLE_VOICES.forEach { voices ->
        val shifts = voices.sequence().run { listOf(upper, bass) }.map { it.keys }.flatMap { keys ->
            val (first, second) = keys.chunked(keys.size / 2)
            first.zip(second) { a, b -> b - a }
        }.toSet()

        assertTrue("${voices.name} $shifts", shifts.size == 1 && 0 !in shifts)
    }

    @Test
    fun `동기 분할은 가락의 앞부분만 떼어 되풀이한다`() {
        val keys = voiced(C_MAJOR).fragmentation().upper.keys
        val motif = keys.take(4)

        assertEquals(4, motif.distinct().size)
        assertEquals(motif + motif.take(2) + motif.take(2), keys)
    }

    @Test
    fun `샤콘은 같은 베이스를 되풀이하며 갈수록 촘촘해진다`() {
        val phrase = voices.chaconne()
        val round = voices.chords.size * 3 * BEAT

        assertEquals(1, (0..2).map { phrase.bass.part(it, round) }.distinct().size)
        (0..2).map { phrase.upper.part(it, round).starts.size }.zipWithNext { before, after -> assertTrue(before < after) }
    }
}
