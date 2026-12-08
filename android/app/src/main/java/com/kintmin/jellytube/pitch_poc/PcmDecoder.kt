package com.kintmin.jellytube.pitch_poc

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.nio.ByteOrder

/** 음원 파일 전체를 [targetSampleRate] 모노 float PCM(-1~1)으로 디코딩한다. */
internal suspend fun decodeToMonoPcm(audioFileFullPath: String, targetSampleRate: Int): FloatArray {
    val extractor = MediaExtractor()
    var codec: MediaCodec? = null
    val chunks = mutableListOf<FloatArray>()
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

        var sampleRate = inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        var channelCount = inputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        // 출력 규격은 INFO_OUTPUT_FORMAT_CHANGED 뒤에 확정되므로 첫 출력에서 만든다.
        var resampler: MonoResampler? = null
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
                    val shorts = buffer.order(ByteOrder.nativeOrder()).asShortBuffer()
                    val mono = FloatArray(shorts.remaining() / channelCount) {
                        var sum = 0f
                        repeat(channelCount) { sum += shorts.get() / SHORT_SCALE }
                        sum / channelCount
                    }
                    val r = resampler ?: MonoResampler(sampleRate, targetSampleRate).also { resampler = it }
                    chunks += if (sampleRate == targetSampleRate) mono else r.resample(mono)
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
    val out = FloatArray(chunks.sumOf { it.size })
    var pos = 0
    for (c in chunks) {
        c.copyInto(out, pos)
        pos += c.size
    }
    return out
}

private const val TIMEOUT_US = 10_000L

/** 16-bit 최솟값(-32768)의 절댓값. 이걸로 나눠야 -1.0 을 넘지 않는다. */
private const val SHORT_SCALE = 32768f
