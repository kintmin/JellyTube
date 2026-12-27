package com.kintmin.domain.melody_studio.rule

import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNote.Companion.TICKS_PER_BEAT
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.pow

class MelodyMixerTest {

    private val sampleRate = 48_000

    private fun layer(vararg notes: MelodyNote, isMuted: Boolean = false) =
        MelodyNoteLayer(MelodyInstrument.LEAD, notes.toList(), isMuted = isMuted)

    private fun render(layers: List<MelodyNoteLayer>, seconds: Double, bpm: Double = 60.0, from: Double = 0.0): FloatArray {
        val frames = (seconds * sampleRate).toInt()
        return FloatArray(frames * 2).also { out ->
            MelodyMixer(layers, bpm, sampleRate) { null }.apply { seekTo((from * sampleRate).toLong()) }.render(out, frames)
        }
    }

    private fun FloatArray.peak(from: Double, to: Double): Float =
        slice((from * sampleRate).toInt() * 2 until (to * sampleRate).toInt() * 2).maxOf { abs(it) }

    @Test
    fun `BPM 을 두 배로 올리면 음표가 절반 시각에 울린다`() {
        val layers = listOf(layer(MelodyNote(TICKS_PER_BEAT, TICKS_PER_BEAT, 69)))

        val slow = render(layers, seconds = 1.5, bpm = 60.0)
        val fast = render(layers, seconds = 1.5, bpm = 120.0)

        assertEquals(0f, slow.peak(0.0, 0.99))
        assertTrue(slow.peak(1.0, 1.1) > 0.05f)
        assertEquals(0f, fast.peak(0.0, 0.49))
        assertTrue(fast.peak(0.5, 0.6) > 0.05f)
    }

    @Test
    fun `건반에서 벗어난 만큼 음높이가 달라진다`() {
        fun crossings(cents: Int): Int = render(listOf(layer(MelodyNote(0, TICKS_PER_BEAT, 69, cents = cents))), seconds = 1.0)
            .filterIndexed { index, _ -> index % 2 == 0 }.zipWithNext().count { (one, next) -> one < 0 && next >= 0 }

        assertEquals(crossings(0) * 2f.pow(0.5f / 12), crossings(50).toFloat(), 2f)
    }

    @Test
    fun `음의 중간으로 옮겨도 울리던 음이 들린다`() {
        val layers = listOf(layer(MelodyNote(0, TICKS_PER_BEAT * 4, 69)))

        assertTrue(render(layers, seconds = 0.1, from = 2.0).peak(0.0, 0.1) > 0.05f)
    }

    @Test
    fun `이미 끝난 음은 옮긴 자리에서 들리지 않는다`() {
        val layers = listOf(layer(MelodyNote(0, TICKS_PER_BEAT, 69)))

        assertEquals(0f, render(layers, seconds = 0.5, from = 2.0).peak(0.0, 0.5))
    }

    @Test
    fun `나눠 채워도 한 번에 채운 것과 같다`() {
        val layers = listOf(layer(MelodyNote(0, TICKS_PER_BEAT, 60), MelodyNote(TICKS_PER_BEAT / 2, TICKS_PER_BEAT, 64)))
        val whole = render(layers, seconds = 1.0)

        val mixer = MelodyMixer(layers, 60.0, sampleRate) { null }
        val chunk = FloatArray(1_000 * 2)
        val pieces = (0 until 48).flatMap { mixer.render(chunk, 1_000); chunk.toList() }

        assertEquals(whole.toList(), pieces)
    }

    @Test
    fun `같은 높이가 바로 이어지면 뒤 음도 울린다`() {
        val layers = listOf(layer(MelodyNote(0, TICKS_PER_BEAT, 69), MelodyNote(TICKS_PER_BEAT, TICKS_PER_BEAT, 69)))

        assertTrue(render(layers, seconds = 2.0).peak(1.5, 1.9) > 0.05f)
    }

    @Test
    fun `낼 수 있는 소리 수가 모자라도 누르고 있는 음은 끊기지 않는다`() {
        val held = MelodyNote(0, TICKS_PER_BEAT * 4, 40)
        val chords = (0..1).flatMap { beat ->
            List(ChipSynth.VOICE_COUNT - 1) { MelodyNote(beat * TICKS_PER_BEAT, TICKS_PER_BEAT, 60 + it) }
        }

        assertTrue(render(listOf(layer(held, *chords.toTypedArray())), seconds = 4.0).peak(3.0, 3.9) > 0.05f)
    }

    @Test
    fun `음소거한 레이어는 섞이지 않는다`() {
        val layers = listOf(layer(MelodyNote(0, TICKS_PER_BEAT, 69), isMuted = true))

        assertEquals(0f, render(layers, seconds = 1.0).peak(0.0, 1.0))
    }

    @Test
    fun `레이어를 가득 겹쳐도 최대 음량을 넘지 않는다`() {
        val chord = (0 until 8).map { MelodyNote(0, TICKS_PER_BEAT, 60 + it, velocity = 127) }
        val layers = List(8) { layer(*chord.toTypedArray()) }

        assertTrue(render(layers, seconds = 1.0).peak(0.0, 1.0) <= 1f)
    }

    @Test
    fun `길이는 마지막 음의 여운까지 담는다`() {
        val layers = listOf(MelodyNoteLayer(MelodyInstrument.DRUMS, listOf(MelodyNote(TICKS_PER_BEAT, TICKS_PER_BEAT / 4, 49))))
        val length = MelodyMixer(layers, 60.0, sampleRate) { null }.lengthFrames.toDouble() / sampleRate

        val afterEnd = render(layers, seconds = 1.0, from = length)
        assertTrue(render(layers, seconds = 0.1, from = 1.5).peak(0.0, 0.1) > 0.001f)
        assertTrue(length > 1.5)
        assertTrue(afterEnd.peak(0.0, 1.0) < 0.001f)
    }
}
