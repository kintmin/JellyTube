package com.kintmin.data.engine.audio_editor

import android.media.AudioFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class PcmPeakWriterTest {

    private companion object {
        const val SAMPLE_RATE = 1_000
        const val DURATION_US = 1_000_000L
        const val NOT_READ = -1
    }

    /** 1초, 1,000프레임, 10칸. 칸마다 진폭이 다르다. */
    private fun amplitudeAt(frame: Int) = ((frame / 100 + 1) * 1_000).toShort()

    private val expected = List(10) { (it + 1) * 1_000 }

    private fun pcm(frames: IntRange, channelCount: Int = 1): ByteBuffer =
        ByteBuffer.allocate(frames.count() * channelCount * Short.SIZE_BYTES).order(ByteOrder.nativeOrder()).apply {
            for (frame in frames) repeat(channelCount) { putShort(amplitudeAt(frame)) }
        }

    private fun PcmPeakWriter.write(frames: IntRange, channelCount: Int = 1): Int {
        val buffer = pcm(frames, channelCount)
        return write(
            buffer = buffer,
            offset = 0,
            size = buffer.capacity(),
            startUs = frames.first * 1_000L,
            sampleRate = SAMPLE_RATE,
            channelCount = channelCount,
            pcmEncoding = AudioFormat.ENCODING_PCM_16BIT,
        )
    }

    @Test
    fun `버퍼 하나가 여러 칸에 걸치면 걸친 칸을 모두 제 소리로 채운다`() {
        for (channelCount in 1..2) {
            val peaks = IntArray(10) { NOT_READ }
            val writer = PcmPeakWriter(peaks, DURATION_US, firstBucket = 0, endBucket = 10)

            writer.write(0..369, channelCount)
            writer.write(370..999, channelCount)

            assertEquals(expected, peaks.toList())
        }
    }

    @Test
    fun `구간 경계에 걸친 버퍼는 맡은 칸만 채운다`() {
        val peaks = IntArray(10) { NOT_READ }

        val reached = PcmPeakWriter(peaks, DURATION_US, firstBucket = 3, endBucket = 6).write(0..999)

        assertEquals(List(10) { if (it in 3..5) expected[it] else NOT_READ }, peaks.toList())
        assertTrue(reached >= 6)
    }
}
