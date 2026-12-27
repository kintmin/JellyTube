package com.kintmin.domain.chord_studio.model

import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyScore
import org.junit.Assert.assertEquals
import org.junit.Test

class ChordPerformanceTest {

    /** 화음마다 [beats] 박씩 치는 것. 같은 번호가 이어지면 길게 늘인 화음이다. */
    private fun performanceOf(vararg beats: Pair<Int, Int>): ChordPerformance {
        val starts = beats.runningFold(0) { start, (_, length) -> start + length }
        val cues = beats.zip(starts) { (index, _), start -> ChordCue(start * MelodyNote.TICKS_PER_BEAT, index) }
        return ChordPerformance(MelodyScore(), cues)
    }

    private fun ChordPerformance.beatsAround(index: Int): Pair<Int, Int?> =
        startTickInto(index) / MelodyNote.TICKS_PER_BEAT to endTickOutOf(index)?.let { it / MelodyNote.TICKS_PER_BEAT }

    @Test
    fun `고른 화음은 바로 앞 화음부터 바로 다음 화음까지 이어 듣는다`() {
        val even = performanceOf(0 to 4, 1 to 4, 2 to 4, 3 to 4, 4 to 4)

        assertEquals(4 to 16, even.beatsAround(2))
        assertEquals(0 to 8, even.beatsAround(0))
        assertEquals(12 to null, even.beatsAround(4))
    }

    @Test
    fun `짧은 이웃은 그 너머까지, 길게 늘인 이웃은 맞닿은 칸만 듣는다`() {
        val short = performanceOf(0 to 4, 1 to 1, 2 to 2, 3 to 1, 4 to 4, 5 to 4)
        assertEquals(0 to 12, short.beatsAround(2))

        val long = performanceOf(0 to 4, 0 to 4, 1 to 4, 1 to 4, 2 to 4, 2 to 4)
        assertEquals(4 to 20, long.beatsAround(1))
    }

    @Test
    fun `거꾸로 치거나 되풀이하는 방식은 그 화음이 처음 울리는 자리의 앞뒤를 듣는다`() {
        assertEquals(0 to null, performanceOf(2 to 4, 1 to 4, 0 to 4).beatsAround(1))
        assertEquals(0 to 6, performanceOf(0 to 2, 1 to 2, 2 to 2, 0 to 2, 1 to 2, 2 to 2).beatsAround(1))
    }

    @Test
    fun `앞 화음과 겹쳐 따로 울리지 않는 화음은 처음부터 끝까지 듣는다`() {
        assertEquals(0 to null, performanceOf(0 to 4, 2 to 4).beatsAround(1))
    }
}
