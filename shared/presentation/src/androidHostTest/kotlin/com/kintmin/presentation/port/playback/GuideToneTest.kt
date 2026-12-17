package com.kintmin.presentation.port.playback

import com.kintmin.domain.karaoke_pitch.model.PitchNote
import com.kintmin.presentation.port.playback.GuideTone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class GuideToneTest {

    // 440Hz 한 주기가 정확히 100프레임이 되는 샘플레이트
    private val sampleRate = 44_000

    private fun render(notes: List<PitchNote>, startFrame: Long, frames: Int): FloatArray =
        FloatArray(frames).also { GuideTone(notes, sampleRate).render(startFrame, it, frames) }

    @Test
    fun `음표 밖은 소리가 없다`() {
        val out = render(listOf(PitchNote(1_000, 2_000, 69)), startFrame = 0, frames = 44_000)

        assertTrue(out.all { it == 0f })
    }

    @Test
    fun `음표는 0 에서 시작해 서서히 커진다`() {
        val out = render(listOf(PitchNote(0, 1_000, 69)), startFrame = 0, frames = 441)

        assertEquals(0f, out[0])
        assertTrue(out.take(20).maxOf { abs(it) } < out.drop(400).maxOf { abs(it) })
    }

    @Test
    fun `MIDI 69 는 440Hz 로 되풀이된다`() {
        val out = render(listOf(PitchNote(0, 1_000, 69)), startFrame = 0, frames = 20_000)

        for (i in 1_000 until 10_000) assertEquals(out[i], out[i + 100], 1e-4f)
    }

    @Test
    fun `어느 위치에서 시작해도 같은 소리가 난다`() {
        val notes = listOf(PitchNote(0, 500, 60), PitchNote(600, 1_200, 64))
        val whole = render(notes, startFrame = 0, frames = 44_000)
        val tail = render(notes, startFrame = 30_000, frames = 14_000)

        for (i in tail.indices) assertEquals(whole[30_000 + i], tail[i], 1e-6f)
    }
}
