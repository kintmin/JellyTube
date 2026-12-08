package com.kintmin.jellytube.pitch_poc

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.nio.ByteOrder
import java.nio.ShortBuffer

/** 음원 파일 전체를 원래 샘플레이트의 모노 float PCM(-1~1)으로 디코딩한다. */
internal suspend fun decodeToMonoPcm(audioFileFullPath: String): Pair<FloatArray, Int> {
    val chunks = mutableListOf<FloatArray>()
    var rate = 0
    decodePcmBlocks(audioFileFullPath) { shorts, sampleRate, channelCount ->
        rate = sampleRate
        chunks += FloatArray(shorts.remaining() / channelCount) {
            var sum = 0f
            repeat(channelCount) { sum += shorts.get() / SHORT_SCALE }
            sum / channelCount
        }
    }
    return chunks.concat() to rate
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

private const val TIMEOUT_US = 10_000L

/** 16-bit 최솟값(-32768)의 절댓값. 이걸로 나눠야 -1.0 을 넘지 않는다. */
private const val SHORT_SCALE = 32768f
