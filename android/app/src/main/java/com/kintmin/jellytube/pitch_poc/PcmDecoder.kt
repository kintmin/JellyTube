package com.kintmin.jellytube.pitch_poc

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.nio.ByteOrder
import java.nio.ShortBuffer

/** 음원 파일 전체를 [targetSampleRate] 모노 float PCM(-1~1)으로 디코딩한다. */
internal suspend fun decodeToMonoPcm(audioFileFullPath: String, targetSampleRate: Int): FloatArray {
    val chunks = mutableListOf<FloatArray>()
    var resampler: MonoResampler? = null
    decodePcmBlocks(audioFileFullPath) { shorts, sampleRate, channelCount ->
        val mono = FloatArray(shorts.remaining() / channelCount) {
            var sum = 0f
            repeat(channelCount) { sum += shorts.get() / SHORT_SCALE }
            sum / channelCount
        }
        val r = resampler ?: MonoResampler(sampleRate, targetSampleRate).also { resampler = it }
        chunks += if (sampleRate == targetSampleRate) mono else r.resample(mono)
    }
    return chunks.concat()
}

/**
 * 음원 파일 전체를 [targetSampleRate] 스테레오 16-bit PCM 으로 디코딩한다(모노 음원은 양쪽에 복제).
 * float 이 아니라 short 로 들고 있는 것은 4분 넘는 곡의 44.1kHz 스테레오가 256MB 힙 한도에 걸리기 때문이다.
 */
internal suspend fun decodeToStereoPcm(audioFileFullPath: String, targetSampleRate: Int): Pair<ShortArray, ShortArray> {
    val left = mutableListOf<ShortArray>()
    val right = mutableListOf<ShortArray>()
    var resamplers: Pair<MonoResampler, MonoResampler>? = null
    decodePcmBlocks(audioFileFullPath) { shorts, sampleRate, channelCount ->
        val frames = shorts.remaining() / channelCount
        val l = FloatArray(frames)
        val r = FloatArray(frames)
        for (i in 0 until frames) {
            l[i] = shorts.get(i * channelCount) / SHORT_SCALE
            r[i] = shorts.get(i * channelCount + minOf(1, channelCount - 1)) / SHORT_SCALE
        }
        if (sampleRate == targetSampleRate) {
            left += l.toPcm16()
            right += r.toPcm16()
        } else {
            val (rl, rr) = resamplers
                ?: (MonoResampler(sampleRate, targetSampleRate) to MonoResampler(sampleRate, targetSampleRate))
                    .also { resamplers = it }
            left += rl.resample(l).toPcm16()
            right += rr.resample(r).toPcm16()
        }
    }
    val l = left.concatShorts()
    left.clear()
    val r = right.concatShorts()
    val n = minOf(l.size, r.size)
    return l.copyOf(n) to r.copyOf(n)
}

private suspend fun decodePcmBlocks(
    audioFileFullPath: String,
    onBlock: (shorts: ShortBuffer, sampleRate: Int, channelCount: Int) -> Unit,
) {
    val extractor = MediaExtractor()
    var codec: MediaCodec? = null
    try {
        extractor.setDataSource(audioFileFullPath)
        val trackIndex = (0 until extractor.trackCount).first { index ->
            extractor.getTrackFormat(index).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
        }
        val inputFormat = extractor.getTrackFormat(trackIndex)
        extractor.selectTrack(trackIndex)
        codec = MediaCodec.createDecoderByType(requireNotNull(inputFormat.getString(MediaFormat.KEY_MIME)))
        codec.configure(inputFormat, null, null, 0)
        codec.start()

        // 출력 규격은 INFO_OUTPUT_FORMAT_CHANGED 뒤에 확정된다.
        var sampleRate = inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        var channelCount = inputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        val info = MediaCodec.BufferInfo()
        var inputDone = false
        var outputDone = false
        while (!outputDone) {
            currentCoroutineContext().ensureActive()
            if (!inputDone) {
                val inIndex = codec.dequeueInputBuffer(TIMEOUT_US)
                if (inIndex >= 0) {
                    val size = extractor.readSampleData(requireNotNull(codec.getInputBuffer(inIndex)), 0)
                    if (size < 0) {
                        codec.queueInputBuffer(inIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        inputDone = true
                    } else {
                        codec.queueInputBuffer(inIndex, 0, size, extractor.sampleTime, 0)
                        extractor.advance()
                    }
                }
            }
            val outIndex = codec.dequeueOutputBuffer(info, TIMEOUT_US)
            if (outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                sampleRate = codec.outputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                channelCount = codec.outputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            } else if (outIndex >= 0) {
                val buffer = codec.getOutputBuffer(outIndex)
                val isConfig = info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0
                if (buffer != null && info.size > 0 && !isConfig) {
                    buffer.position(info.offset)
                    buffer.limit(info.offset + info.size)
                    onBlock(buffer.order(ByteOrder.nativeOrder()).asShortBuffer(), sampleRate, channelCount)
                }
                codec.releaseOutputBuffer(outIndex, false)
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outputDone = true
            }
        }
    } finally {
        codec?.let {
            runCatching { it.stop() }
            it.release()
        }
        extractor.release()
    }
}

private fun List<FloatArray>.concat(): FloatArray {
    val out = FloatArray(sumOf { it.size })
    var pos = 0
    for (c in this) {
        c.copyInto(out, pos)
        pos += c.size
    }
    return out
}

private fun List<ShortArray>.concatShorts(): ShortArray {
    val out = ShortArray(sumOf { it.size })
    var pos = 0
    for (c in this) {
        c.copyInto(out, pos)
        pos += c.size
    }
    return out
}

private fun FloatArray.toPcm16() = ShortArray(size) { (this[it] * SHORT_SCALE).coerceIn(-32768f, 32767f).toInt().toShort() }

private const val TIMEOUT_US = 10_000L

/** 16-bit 최솟값(-32768)의 절댓값. 이걸로 나눠야 -1.0 을 넘지 않는다. */
internal const val SHORT_SCALE = 32768f
