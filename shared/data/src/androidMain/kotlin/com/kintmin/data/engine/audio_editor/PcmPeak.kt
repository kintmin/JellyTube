package com.kintmin.data.engine.audio_editor

import android.media.AudioFormat
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

/**
 * PCM 버퍼 [offset]부터 [size]바이트 구간의 최대 절대 진폭. 16비트 기준(0..32767)으로 맞춘다.
 *
 * [scratch] 는 16비트 구간을 한 번에 복사해 받는 자리이고 `size / 2` 이상이어야 한다. 호출자가
 * 들고 다시 쓴다 — 버퍼마다 새로 잡으면 디코더가 내는 버퍼 수만큼 배열이 생긴다.
 */
internal fun peakOf(buffer: ByteBuffer, offset: Int, size: Int, pcmEncoding: Int, scratch: ShortArray): Int {
    val view = buffer.duplicate().apply {
        position(offset)
        limit(offset + size)
        order(ByteOrder.nativeOrder())
    }

    var peak = 0
    when (pcmEncoding) {
        AudioFormat.ENCODING_PCM_FLOAT -> {
            val floatBuffer = view.asFloatBuffer()
            while (floatBuffer.hasRemaining()) {
                val value = (abs(floatBuffer.get()) * Short.MAX_VALUE).toInt()
                if (value > peak) peak = value
            }
        }

        AudioFormat.ENCODING_PCM_8BIT -> {
            while (view.hasRemaining()) {
                // 8비트 PCM은 unsigned라 128이 무음 기준점이다
                val value = abs((view.get().toInt() and 0xFF) - 128) * 256
                if (value > peak) peak = value
            }
        }

        else -> {
            val shortBuffer = view.asShortBuffer()
            val count = shortBuffer.remaining()
            shortBuffer.get(scratch, 0, count)
            for (index in 0 until count) {
                val value = abs(scratch[index].toInt())
                if (value > peak) peak = value
            }
        }
    }
    return peak
}
