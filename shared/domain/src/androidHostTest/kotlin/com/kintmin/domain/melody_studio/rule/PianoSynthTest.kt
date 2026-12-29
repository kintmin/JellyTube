package com.kintmin.domain.melody_studio.rule

import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNote.Companion.TICKS_PER_BEAT
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

class PianoSynthTest {

    private val sampleRate = 48_000

    private fun render(notes: List<MelodyNote>, seconds: Double, bpm: Double = 60.0, from: Double = 0.0): FloatArray {
        val frames = (seconds * sampleRate).toInt()
        return FloatArray(frames * 2).also { out ->
            PianoSynth(notes, bpm, sampleRate).apply { seekTo((from * sampleRate).toLong()) }.addTo(out, frames, volume = 1f)
        }
    }

    private fun FloatArray.peak(from: Double, to: Double): Float =
        slice((from * sampleRate).toInt() * 2 until (to * sampleRate).toInt() * 2).maxOf { abs(it) }

    @Test
    fun `BPM 을 두 배로 올리면 음표가 절반 시각에 울린다`() {
        val notes = listOf(MelodyNote(TICKS_PER_BEAT, TICKS_PER_BEAT, 69))

        val slow = render(notes, seconds = 1.5, bpm = 60.0)
        val fast = render(notes, seconds = 1.5, bpm = 120.0)

        assertEquals(0f, slow.peak(0.0, 0.99))
        assertTrue(slow.peak(1.0, 1.1) > 0.05f)
        assertEquals(0f, fast.peak(0.0, 0.49))
        assertTrue(fast.peak(0.5, 0.6) > 0.05f)
    }

    @Test
    fun `건반 어디서나 적힌 높이로 울린다`() {
        fun FloatArray.strengthOf(hertz: Double): Double {
            var real = 0.0
            var imaginary = 0.0
            for (i in 0 until sampleRate) {
                val sample = this[(i + sampleRate / 10) * 2] * (1 - cos(2 * PI * i / sampleRate))
                real += sample * cos(2 * PI * hertz * i / sampleRate)
                imaginary += sample * sin(2 * PI * hertz * i / sampleRate)
            }
            return real * real + imaginary * imaginary
        }
        for (midi in listOf(40, 52, 60, 69, 76, 84)) for (cents in listOf(-50, 0, 50)) {
            val out = render(listOf(MelodyNote(0, TICKS_PER_BEAT * 2, midi, cents = cents)), seconds = 1.1)
            val (lower, exact, higher) = listOf(-6, 0, 6).map { out.strengthOf(440 * 2.0.pow((midi - 69 + (cents + it) / 100.0) / 12)) }

            assertTrue("$midi $cents", exact > lower && exact > higher)
        }
    }

    @Test
    fun `나눠 채워도 한 번에 채운 것과 같다`() {
        val notes = listOf(MelodyNote(0, TICKS_PER_BEAT, 40), MelodyNote(TICKS_PER_BEAT / 2, TICKS_PER_BEAT / 3, 64))
        val whole = render(notes, seconds = 1.0)

        listOf(1, 77, 1_000).forEach { size ->
            val synth = PianoSynth(notes, 60.0, sampleRate)
            val pieces = (0 until sampleRate / size).flatMap { FloatArray(size * 2).also { synth.addTo(it, size, volume = 1f) }.toList() }

            assertEquals("$size", whole.take(pieces.size), pieces)
        }
    }

    @Test
    fun `음의 중간으로 옮겨도 처음부터 들은 것과 똑같이 이어진다`() {
        val notes = listOf(MelodyNote(1, TICKS_PER_BEAT * 3, 48), MelodyNote(TICKS_PER_BEAT, TICKS_PER_BEAT / 2, 64))
        val whole = render(notes, seconds = 2.0)

        listOf(0.5, 1.0, 1.70001).forEach { from ->
            val moved = render(notes, seconds = 0.2, from = from)
            assertEquals("$from", whole.drop((from * sampleRate).toInt() * 2).take(moved.size), moved.toList())
        }
    }

    @Test
    fun `소리를 내던 중에 옮겨도 앞서 내던 소리가 섞이지 않는다`() {
        for (midi in 84..96) {
            val notes = listOf(MelodyNote(0, TICKS_PER_BEAT, 40), MelodyNote(TICKS_PER_BEAT * 5, TICKS_PER_BEAT, midi))
            val synth = PianoSynth(notes, 60.0, sampleRate).apply { addTo(FloatArray(sampleRate), sampleRate / 2, volume = 1f) }
            val moved = FloatArray(sampleRate).also { out ->
                synth.seekTo(5L * sampleRate)
                synth.addTo(out, sampleRate / 2, volume = 1f)
            }

            assertEquals("$midi", render(notes, seconds = 0.5, from = 5.0).toList(), moved.toList())
        }
    }

    @Test
    fun `이미 끝난 음은 옮긴 자리에서 들리지 않는다`() {
        assertEquals(0f, render(listOf(MelodyNote(0, TICKS_PER_BEAT, 69)), seconds = 0.5, from = 3.0).peak(0.0, 0.5))
    }

    @Test
    fun `낼 수 있는 소리 수가 모자라도 누르고 있는 음은 끊기지 않는다`() {
        val held = MelodyNote(0, TICKS_PER_BEAT * 3, 48)
        val short = List(60) { MelodyNote(TICKS_PER_BEAT + it, 10, 60 + it % 30) }

        val alone = render(listOf(held), seconds = 3.0).peak(2.8, 2.9)
        assertTrue(render(short + held, seconds = 3.0).peak(2.8, 2.9) > alone / 2)
    }

    @Test
    fun `길이는 마지막 음의 여운까지 담는다`() {
        listOf(28, 60, 96).forEach { midi ->
            val notes = listOf(MelodyNote(0, TICKS_PER_BEAT, midi, velocity = 127))
            val length = PianoSynth(notes, 60.0, sampleRate).lengthFrames.toDouble() / sampleRate

            assertTrue("$midi", render(notes, length).peak(length - 0.05, length) < 0.001f)
        }
    }

    @Test
    fun `건반과 세기와 표본율이 어떻든 값이 터지지 않는다`() {
        for (rate in listOf(44_100, 48_000)) for (midi in 0..127 step 3) for (velocity in listOf(1, 64, 127)) {
            val synth = PianoSynth(listOf(MelodyNote(0, TICKS_PER_BEAT / 2, midi, velocity)), bpm = 120.0, rate)
            val out = FloatArray(rate).also { synth.addTo(it, rate / 2, volume = 1f) }

            assertTrue("$rate $midi $velocity", out.all { it.isFinite() && abs(it) < 2f })
        }
    }
}
