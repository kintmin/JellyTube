package com.kintmin.domain.melody_studio.rule

import com.kintmin.domain.audio_edit.model.AudioEditClip
import com.kintmin.domain.audio_edit.model.AudioEditTimeline
import com.kintmin.domain.melody_studio.model.MelodyAudioLayer
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyLayer
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNote.Companion.TICKS_PER_BEAT
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.port.MelodyPcm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class MelodyMixerAudioLayerTest {

    private val outputRate = 48_000
    private val material = MelodyMaterial.AppAudio(1)

    /** 왼쪽은 [hz], 오른쪽은 무음인 3초짜리 음원. */
    private class Tone(override val sampleRate: Int, private val hz: Double) : MelodyPcm {
        override val durationMs = 3_000L

        fun at(seconds: Double): Double = 0.5 * sin(2 * PI * hz * seconds)

        override fun read(startFrame: Long, out: FloatArray, frameCount: Int) {
            for (i in 0 until frameCount) {
                val frame = startFrame + i
                out[i * 2] = if (frame in 0 until sampleRate * 3L) at(frame.toDouble() / sampleRate).toFloat() else 0f
                out[i * 2 + 1] = 0f
            }
        }
    }

    /** 원본 1초~2초를 0.5초 자리에 놓는다. */
    private val moved = MelodyAudioLayer(
        material,
        AudioEditTimeline(originDurationMs = 3_000, clips = listOf(AudioEditClip(1_000, 2_000, positionMs = 500)), endMs = 2_000),
    )

    private fun mixer(layers: List<MelodyLayer>, pcmOf: (MelodyMaterial) -> MelodyPcm?) =
        MelodyMixer(layers, bpm = 60.0, outputRate, pcmOf)

    private fun MelodyMixer.left(seconds: Double): List<Float> {
        val frames = (seconds * outputRate).toInt()
        val out = FloatArray(frames * 2)
        render(out, frames)
        return List(frames) { out[it * 2] }
    }

    @Test
    fun `자른 구간을 놓은 자리에서 원본 그대로 낸다`() {
        // 44.1kHz 를 직선으로 이으면 높은 소리가 깎여 이 오차를 넘는다.
        for ((rate, hz) in listOf(48_000 to 1_000.0, 44_100 to 1_000.0, 44_100 to 12_000.0, 22_050 to 1_000.0, 96_000 to 1_000.0)) {
            val tone = Tone(rate, hz)
            val left = mixer(listOf(moved)) { tone }.left(2.0)

            assertTrue(left.take(outputRate / 2).all { it == 0f })
            val error = (outputRate / 2 + 100 until outputRate * 3 / 2 - 100).maxOf { abs(left[it] - tone.at(it.toDouble() / outputRate + 0.5)) }
            assertTrue("$rate Hz 음원의 $hz Hz 오차 $error", error < 0.02)
            assertTrue(left.drop(outputRate * 3 / 2).all { it == 0f })
        }
    }

    @Test
    fun `나눠 채우거나 중간부터 채워도 한 번에 채운 것과 같다`() {
        val tone = Tone(44_100, 1_000.0)
        val whole = mixer(listOf(moved)) { tone }.left(1.0)

        val pieces = mixer(listOf(moved)) { tone }.let { mixer -> (0 until 100).flatMap { mixer.left(0.01) } }
        val tail = mixer(listOf(moved)) { tone }.apply { seekTo(outputRate * 3L / 4) }.left(0.25)

        for (i in whole.indices) assertEquals(whole[i], pieces[i], 0.001f)
        for (i in tail.indices) assertEquals(whole[outputRate * 3 / 4 + i], tail[i], 0.001f)
    }

    @Test
    fun `음원이 아직 열리지 않아도 음표는 울리고 열리면 제자리부터 들린다`() {
        val note = MelodyNoteLayer(MelodyInstrument.LEAD, listOf(MelodyNote(0, TICKS_PER_BEAT, 69)))
        assertTrue(mixer(listOf(note, moved)) { null }.left(0.5).maxOf { abs(it) } > 0.05f)

        val tone = Tone(48_000, 1_000.0)
        var opened: MelodyPcm? = null
        val mixer = mixer(listOf(moved)) { opened }
        assertEquals(0f, mixer.left(1.0).maxOf { abs(it) })
        opened = tone

        val left = mixer.left(0.1)
        assertTrue(left.indices.maxOf { abs(left[it] - tone.at(it.toDouble() / outputRate + 1.5)) } < 0.02)
    }

    @Test
    fun `끝 표시까지가 길이이고 조각을 모두 지운 레이어는 길이에 들지 않는다`() {
        assertEquals(outputRate * 2L, mixer(listOf(moved)) { null }.lengthFrames)
        assertEquals(0L, mixer(listOf(moved.copy(timeline = moved.timeline.copy(clips = emptyList())))) { null }.lengthFrames)
    }
}
