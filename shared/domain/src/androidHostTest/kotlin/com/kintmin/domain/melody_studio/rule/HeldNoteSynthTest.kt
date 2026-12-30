package com.kintmin.domain.melody_studio.rule

import com.kintmin.domain.melody_studio.model.MelodyInstrument
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.pow

class HeldNoteSynthTest {

    private val sampleRate = 48_000
    private val chunk = sampleRate / 50
    private val out = FloatArray(chunk * 2)

    private fun HeldNoteSynth.peakOfNext(): Float {
        assertEquals(chunk, render(out, chunk))
        return out.maxOf(::abs)
    }

    /** 1초 동안 파형이 오르내린 횟수. 음높이에 비례한다. */
    private fun HeldNoteSynth.crossingsInSecond(): Int {
        val samples = List(50) { render(out, chunk); out.filterIndexed { i, _ -> i % 2 == 0 } }.flatten()
        return samples.zipWithNext().count { (a, b) -> a < 0 && b >= 0 }
    }

    @Test
    fun `놓을 때까지 소리가 이어지고 놓으면 끝난다`() {
        val synth = HeldNoteSynth(MelodyInstrument.LEAD, pitch = 69.0, sampleRate)
        repeat(500) { assertTrue(synth.peakOfNext() > 0.01f) }

        synth.release()

        assertTrue((1..50).any { synth.render(out, chunk) == 0 })
    }

    @Test
    fun `눌렀다 바로 놓아도 소리가 난다`() {
        val synth = HeldNoteSynth(MelodyInstrument.LEAD, pitch = 69.0, sampleRate)

        synth.release()

        assertTrue(synth.peakOfNext() > 0.01f)
        assertTrue((1..50).any { synth.render(out, chunk) == 0 })
    }

    @Test
    fun `피아노도 옮긴 음까지 들리고 놓으면 여운 뒤에 끝난다`() {
        val synth = HeldNoteSynth(MelodyInstrument.PIANO, pitch = 60.0, sampleRate)
        assertTrue(synth.peakOfNext() > 0.01f)

        synth.moveTo(64.0)
        assertTrue(synth.peakOfNext() > 0.01f)

        synth.release()
        assertTrue((1..500).any { synth.render(out, chunk) == 0 })
    }

    @Test
    fun `누른 채 음을 옮기면 끊기지 않고 새 음높이로 이어진다`() {
        val synth = HeldNoteSynth(MelodyInstrument.BASS, pitch = 57.0, sampleRate)
        val before = synth.crossingsInSecond()

        synth.moveTo(69.0)

        repeat(5) { assertTrue(synth.peakOfNext() > 0.01f) }
        assertEquals(before * 2f, synth.crossingsInSecond().toFloat(), 4f)
    }

    @Test
    fun `건반 사이의 음은 두 건반의 가운데 높이로 울린다`() {
        val synth = HeldNoteSynth(MelodyInstrument.BASS, pitch = 69.5, sampleRate)

        assertEquals(440 * 2f.pow(0.5f / 12), synth.crossingsInSecond().toFloat(), 2f)
    }
}
