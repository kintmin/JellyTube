package com.kintmin.musictheory

import com.kintmin.musictheory.Scale.AEOLIAN
import com.kintmin.musictheory.Scale.BLUES
import com.kintmin.musictheory.Scale.DORIAN
import com.kintmin.musictheory.Scale.HARMONIC_MINOR
import com.kintmin.musictheory.Scale.IONIAN
import com.kintmin.musictheory.Scale.LOCRIAN
import com.kintmin.musictheory.Scale.LYDIAN
import com.kintmin.musictheory.Scale.MELODIC_MINOR
import com.kintmin.musictheory.Scale.MIXOLYDIAN
import com.kintmin.musictheory.Scale.OCTATONIC
import com.kintmin.musictheory.Scale.PENTATONIC
import com.kintmin.musictheory.Scale.PHRYGIAN
import com.kintmin.musictheory.Scale.WHOLE_TONE
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ScaleTest {

    /** 이웃한 음 사이의 반음 수. 마지막은 옥타브 위 으뜸음까지다. */
    private val Scale.gaps: List<Int>
        get() = (degrees.map { it.semitones } + 12).zipWithNext { low, high -> high - low }

    @Test
    fun `선법은 장음계를 다른 음에서 시작한 것이다`() {
        listOf(IONIAN, DORIAN, PHRYGIAN, LYDIAN, MIXOLYDIAN, AEOLIAN, LOCRIAN).forEachIndexed { start, mode ->
            assertEquals(IONIAN.gaps.drop(start) + IONIAN.gaps.take(start), mode.gaps, "$mode")
        }
    }

    @Test
    fun `화성단음계는 자연단음계의 7음을 올리고 가락단음계는 6음까지 올린다`() {
        assertEquals(AEOLIAN.pitchClasses - 10 + 11, HARMONIC_MINOR.pitchClasses)
        assertEquals(HARMONIC_MINOR.pitchClasses - 8 + 9, MELODIC_MINOR.pitchClasses)
    }

    @Test
    fun `5음 음계에는 반음이 없고 온음음계는 간격이 모두 온음이다`() {
        assertTrue(PENTATONIC.gaps.all { it > 1 })
        assertEquals(setOf(2), WHOLE_TONE.gaps.toSet())
    }

    @Test
    fun `8음 음계는 반음과 온음이 번갈아 나온다`() {
        assertEquals(List(OCTATONIC.gaps.size) { 1 + it % 2 }, OCTATONIC.gaps)
    }

    @Test
    fun `블루스 음계는 3도와 5도와 7도가 내려앉고 완전5도도 남아 있다`() {
        assertTrue(BLUES.pitchClasses.containsAll(setOf(3, 6, 7, 10)))
    }

    @Test
    fun `음을 도에서 세지 않아도 한 글자씩 올라간다`() {
        Scale.entries.filter { it.degrees.size == 7 }.forEach { scale ->
            assertEquals((0..6).toList(), scale.degrees.map { it.steps }, "$scale")
        }
    }

    @Test
    fun `특징음은 그 음계 안에 있다`() {
        Scale.entries.forEach { scale -> scale.characteristic?.let { assertTrue(it in scale.degrees, "$scale") } }
    }
}
