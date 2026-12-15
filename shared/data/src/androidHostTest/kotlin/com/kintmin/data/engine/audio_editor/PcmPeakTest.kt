package com.kintmin.data.engine.audio_editor

import android.media.AudioFormat
import org.junit.Assert.assertEquals
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class PcmPeakTest {

    private fun pcm16BufferOf(vararg samples: Short): ByteBuffer =
        ByteBuffer.allocate(samples.size * Short.SIZE_BYTES)
            .order(ByteOrder.nativeOrder())
            .apply {
                samples.forEach { putShort(it) }
                rewind()
            }

    private fun scratchFor(buffer: ByteBuffer) = ShortArray(buffer.capacity() / Short.SIZE_BYTES)

    @Test
    fun `16비트는 부호를 무시한 최대 진폭을 돌려준다`() {
        val buffer = pcm16BufferOf(100, -3000, 250, 2999)

        val peak = peakOf(
            buffer = buffer,
            offset = 0,
            size = buffer.capacity(),
            pcmEncoding = AudioFormat.ENCODING_PCM_16BIT,
            scratch = scratchFor(buffer),
        )

        assertEquals(3000, peak)
    }

    @Test
    fun `16비트는 구간 밖의 값을 보지 않는다`() {
        val buffer = pcm16BufferOf(10, 20, 9000, 30)

        val peak = peakOf(
            buffer = buffer,
            offset = 0,
            size = 2 * Short.SIZE_BYTES,
            pcmEncoding = AudioFormat.ENCODING_PCM_16BIT,
            scratch = scratchFor(buffer),
        )

        assertEquals(20, peak)
    }

    /** scratch 를 호출자가 들고 다시 쓰므로, 앞 호출이 남긴 값이 다음 결과에 섞이면 안 된다. */
    @Test
    fun `다시 쓰는 scratch 에 앞 호출의 값이 남아도 섞이지 않는다`() {
        val scratch = ShortArray(4)
        val loud = pcm16BufferOf(0, 0, 30000, 0)
        val quiet = pcm16BufferOf(50, 60)

        peakOf(loud, 0, loud.capacity(), AudioFormat.ENCODING_PCM_16BIT, scratch)
        val peak = peakOf(quiet, 0, quiet.capacity(), AudioFormat.ENCODING_PCM_16BIT, scratch)

        assertEquals(60, peak)
    }

    @Test
    fun `8비트는 128을 무음 기준점으로 삼아 16비트로 맞춘다`() {
        val buffer = ByteBuffer.allocate(3).apply {
            put(128.toByte())
            put(138.toByte())
            put(120.toByte())
            rewind()
        }

        val peak = peakOf(
            buffer = buffer,
            offset = 0,
            size = buffer.capacity(),
            pcmEncoding = AudioFormat.ENCODING_PCM_8BIT,
            scratch = ShortArray(0),
        )

        assertEquals(10 * 256, peak)
    }

    @Test
    fun `float 는 0부터 1 사이 값을 16비트로 맞춘다`() {
        val buffer = ByteBuffer.allocate(2 * Float.SIZE_BYTES)
            .order(ByteOrder.nativeOrder())
            .apply {
                putFloat(0.25f)
                putFloat(-0.5f)
                rewind()
            }

        val peak = peakOf(
            buffer = buffer,
            offset = 0,
            size = buffer.capacity(),
            pcmEncoding = AudioFormat.ENCODING_PCM_FLOAT,
            scratch = ShortArray(0),
        )

        assertEquals((0.5f * Short.MAX_VALUE).toInt(), peak)
    }
}
