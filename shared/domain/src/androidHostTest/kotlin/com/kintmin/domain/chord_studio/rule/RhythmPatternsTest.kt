package com.kintmin.domain.chord_studio.rule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RhythmPatternsTest {

    private val voices = voiced(C_MAJOR, F_MINOR)

    private fun Phrase.accents(index: Int, length: Int): List<Int> = part(index, length).filter { it.velocity == ACCENT }.starts

    @Test
    fun `당겨 치기는 화음이 박이 아니라 박 사이에 들어간다`() {
        assertTrue(voices.syncopation().notes.filter { it.midi >= 60 }.all { it.startTick % BEAT == EIGHTH })
    }

    @Test
    fun `스윙은 한 박의 앞이 뒤의 두 배다`() {
        val starts = voices.swing().part(0, 4 * BEAT).starts

        assertEquals((0..3).flatMap { listOf(it * BEAT, it * BEAT + BEAT * 2 / 3) }, starts)
    }

    @Test
    fun `트레시요는 여덟 칸을 셋, 셋, 둘로 나눈다`() {
        assertEquals(listOf(0, 3, 6).map { it * EIGHTH }, voices.tresillo().accents(0, 4 * BEAT))
    }

    @Test
    fun `겹박자는 한 박을 셋으로 나눈다`() {
        assertEquals(List(12) { it * BEAT / 3 }, voices.compoundMeter().part(0, 4 * BEAT).starts)
    }

    @Test
    fun `헤미올라는 세 박 두 마디를 화음은 두 박씩 셋으로 센다`() {
        val (bass, chord) = voices.hemiola().part(0, 6 * BEAT).filter { it.velocity == ACCENT }.partition { it.midi < 48 }

        assertEquals(listOf(0, 3 * BEAT), bass.starts)
        assertEquals(listOf(0, 2 * BEAT, 4 * BEAT), chord.starts)
    }

    @Test
    fun `셋 대 둘은 같은 시간을 위는 셋, 아래는 둘로 나눈다`() {
        val (bass, upper) = voices.threeAgainstTwo().part(0, 2 * BEAT).partition { it.midi < 48 }

        assertEquals(List(2) { it * 2 * BEAT / 2 }, bass.starts)
        assertEquals(List(3) { it * 2 * BEAT / 3 }, upper.starts)
    }

    @Test
    fun `셋과 넷을 겹쳐 세기는 화음이 바뀌어도 위는 세 칸, 아래는 네 칸마다 되풀이한다`() {
        val phrase = voiced(C_MAJOR, C_MAJOR, C_MAJOR).polymeter()
        val columns = phrase.notes.groupBy { it.startTick }.toSortedMap().values.map { it.keys }
        val upper = columns.map { it.max() }
        val lower = columns.map { it.min() }

        assertEquals(upper.take(upper.size - 3), upper.drop(3))
        assertEquals(lower.take(lower.size - 4), lower.drop(4))
        assertTrue(upper.take(upper.size - 4) != upper.drop(4))
    }

    @Test
    fun `일곱으로 세기는 둘, 둘, 셋으로 묶는다`() {
        val bar = voices.sevenEight().part(1, 7 * EIGHTH)

        assertEquals(List(7) { it * EIGHTH }, bar.starts)
        assertEquals(listOf(0, 2, 4).map { it * EIGHTH }, bar.filter { it.velocity == ACCENT }.starts)
    }

    @Test
    fun `자리 옮기기는 센 음이 올 때마다 박에서 같은 만큼 밀리고 화음이 바뀌어도 이어진다`() {
        val accents = voiced(C_MAJOR, F_MINOR, C_MAJOR).displacement().notes.filter { it.velocity == ACCENT }.starts
        val gaps = accents.zipWithNext { a, b -> b - a }.toSet()

        assertTrue("$gaps", gaps.size == 1 && gaps.single() % (2 * BEAT) != 0)
    }

    @Test
    fun `프랑스풍 서곡의 짧은 음은 다음 화음의 맨 위 음 바로 옆에서 들어간다`() = POSSIBLE_VOICES.forEach { voices ->
        val phrase = voices.frenchOverture()
        voices.chords.zipWithNext().forEachIndexed { index, (_, next) ->
            val last = phrase.part(index, 4 * BEAT).maxBy { it.startTick }
            assertTrue("${voices.chords.map { it.keys }} $index", next.top - last.midi in 1..2)
            assertTrue(last.lengthTick < SIXTEENTH)
        }
    }
}
