package com.kintmin.domain.pitch

import com.kintmin.domain.pitch.usecase.ExtractVocalNotesUseCase
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

class ExtractVocalNotesUseCaseTest {

    private val useCase = ExtractVocalNotesUseCase()

    private fun hz(midi: Double) = (440.0 * 2.0.pow((midi - 69) / 12)).toFloat()

    @Test
    fun `반음 경계를 넘나드는 비브라토는 음표 하나다`() {
        // A4 와 A#4 사이(69.5)를 중심으로 ±0.4 반음, 6Hz 비브라토 2초
        val f0 = FloatArray(200) { i -> hz(69.5 + 0.4 * sin(2 * PI * 6 * i / 100.0)) }

        val notes = useCase(f0, hopMs = 10)

        assertEquals(1, notes.size)
    }

    @Test
    fun `노래 중간에 한 옥타브 튄 구간은 접는다`() {
        val f0 = FloatArray(300) { i -> if (i in 100 until 200) hz(79.0) else hz(67.0) }

        val notes = useCase(f0, hopMs = 10)

        assertEquals(listOf(67), notes.map { it.midi })
        assertEquals(0L to 3000L, notes.single().startMs to notes.single().endMs)
    }

    @Test
    fun `짧은 무성 틈으로 끊긴 같은 음은 잇고 긴 쉼은 끊는다`() {
        val f0 = FloatArray(300) { i ->
            when (i) {
                in 50 until 53 -> 0f
                in 150 until 180 -> 0f
                else -> hz(64.0)
            }
        }

        val notes = useCase(f0, hopMs = 10, offsetMs = 5)

        assertEquals(listOf(5L to 1505L, 1805L to 3005L), notes.map { it.startMs to it.endMs })
    }
}
