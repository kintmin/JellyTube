package com.kintmin.musictheory

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class PitchNameTest {

    @Test
    fun `흔히 부르는 이름은 열두 건반을 하나씩 가리킨다`() {
        assertEquals((0 until 12).toList(), PitchName.COMMON.map { it.pitchClass })
    }

    @Test
    fun `정한 건반 이상에서 가장 낮은 음을 찾는다`() {
        PitchName.COMMON.forEach { name ->
            (40..64).forEach { midi ->
                val pitch = name.lowestFrom(midi)

                assertEquals(name, pitch.name)
                assertContains(midi until midi + 12, pitch.midi, "$name $midi")
            }
        }
    }

    @Test
    fun `도에서 옮긴 거리는 어느 음에서 시작해도 글자 사이를 지킨다`() {
        val fSharp = PitchName(PitchLetter.F, accidental = 1)
        val aFlat = PitchName(PitchLetter.A, accidental = -1)

        assertEquals(PitchName(PitchLetter.D), fSharp + aFlat.aboveC)
    }
}
