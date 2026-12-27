package com.kintmin.data.engine.audio_editor

import android.media.AudioFormat
import java.nio.ByteBuffer

/**
 * 디코더가 내는 버퍼를 파형 칸의 경계로 나눠 칸마다 최대 진폭을 [peaks] 에 남긴다.
 *
 * 버퍼 길이는 디코더가 정한다. WAV 는 버퍼 하나가 여러 칸에 걸친다.
 * [firstBucket] 부터 [endBucket] 앞까지만 쓴다.
 */
internal class PcmPeakWriter(
    private val peaks: IntArray,
    private val durationUs: Long,
    private val firstBucket: Int,
    private val endBucket: Int,
) {
    // 버퍼마다 새로 잡으면 버퍼 수만큼 배열이 생긴다. 한 번 잡아 다시 쓴다.
    private var scratch = ShortArray(0)

    /** 버퍼의 마지막 소리가 놓인 칸. [endBucket] 이상이면 맡은 구간을 다 채운 것이다. */
    fun write(
        buffer: ByteBuffer,
        offset: Int,
        size: Int,
        startUs: Long,
        sampleRate: Int,
        channelCount: Int,
        pcmEncoding: Int,
    ): Int {
        if (scratch.size < size / Short.SIZE_BYTES) scratch = ShortArray(size / Short.SIZE_BYTES)
        val bytesPerFrame = channelCount * when (pcmEncoding) {
            AudioFormat.ENCODING_PCM_FLOAT -> Float.SIZE_BYTES
            AudioFormat.ENCODING_PCM_8BIT -> Byte.SIZE_BYTES
            else -> Short.SIZE_BYTES
        }
        val frameCount = size / bytesPerFrame

        var bucket = bucketAt(startUs)
        var frame = 0
        while (frame < frameCount) {
            bucket = bucketAt(startUs + frame * MICROS_PER_SECOND / sampleRate)
            if (bucket >= endBucket) return bucket

            val endFrame = if (bucket == peaks.lastIndex) {
                frameCount
            } else {
                val bucketEndUs = ceilDiv((bucket + 1L) * durationUs, peaks.size.toLong())
                ceilDiv((bucketEndUs - startUs) * sampleRate, MICROS_PER_SECOND)
                    .coerceIn(frame + 1L, frameCount.toLong())
                    .toInt()
            }
            if (bucket >= firstBucket) {
                val peak = peakOf(
                    buffer = buffer,
                    offset = offset + frame * bytesPerFrame,
                    size = (endFrame - frame) * bytesPerFrame,
                    pcmEncoding = pcmEncoding,
                    scratch = scratch,
                )
                if (peak > peaks[bucket]) peaks[bucket] = peak
            }
            frame = endFrame
        }
        return bucket
    }

    private fun bucketAt(timeUs: Long): Int = (timeUs * peaks.size / durationUs).toInt().coerceIn(0, peaks.lastIndex)

    private fun ceilDiv(value: Long, divisor: Long): Long = (value + divisor - 1) / divisor

    private companion object {
        const val MICROS_PER_SECOND = 1_000_000L
    }
}
