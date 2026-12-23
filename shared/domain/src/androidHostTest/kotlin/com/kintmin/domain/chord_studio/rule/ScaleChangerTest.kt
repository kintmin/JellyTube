package com.kintmin.domain.chord_studio.rule

import com.kintmin.musictheory.Scale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScaleChangerTest {

    @Test
    fun `물들인 화음은 그 음계의 음만 쓰고 그 음계임을 알 수 있는 음을 들려준다`() = POSSIBLE_VOICES.forEach { voices ->
        Scale.entries.forEach { scale ->
            val heard = voices.movedInto(scale).flatMap { it.pitchClasses }.map { (it - voices.tonic).mod(12) }.toSet()

            assertTrue("$scale $heard", scale.pitchClasses.containsAll(heard))
            assertTrue("$scale $heard", scale.characteristic == null || scale.characteristic!!.semitones in heard)
        }
    }

    @Test
    fun `일곱 음 음계로 옮겨도 화음의 짜임은 남는다`() {
        val triads = listOf(listOf(0, 2, 4), listOf(3, 5, 0), listOf(4, 6, 1), listOf(5, 0, 2))
        fun keysOf(triad: List<Int>, scale: Scale) = triad.map { 60 + scale.degrees[it].semitones }
        val major = voiced(*triads.map { keysOf(it, Scale.IONIAN) }.toTypedArray())

        Scale.entries.filter { it.degrees.size == 7 }.forEach { scale ->
            val expected = triads.map { triad -> keysOf(triad, scale).map { it % 12 }.toSet() }
            assertEquals("$scale", expected, major.movedInto(scale).map { it.pitchClasses })
        }
    }
}
