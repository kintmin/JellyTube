package com.kintmin.data.karaoke_pitch

import android.content.Context
import com.kintmin.data.local_file.toAudioUri
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.nio.ByteOrder

internal class MonoPcm(val samples: FloatArray, val sampleRate: Int)

/** 음원 전체를 모노 float PCM 으로 디코딩한다. */
internal suspend fun decodeMonoPcm(context: Context, audioFileFullPath: String): MonoPcm {
    val extractor = MediaExtractor()
    var codec: MediaCodec? = null
    try {
        extractor.setDataSource(context, audioFileFullPath.toAudioUri(), null)
        val trackIndex = (0 until extractor.trackCount).firstOrNull { index ->
            extractor.getTrackFormat(index).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
        } ?: throw Exception("오디오 트랙을 찾을 수 없습니다.")
        extractor.selectTrack(trackIndex)
        val trackFormat = extractor.getTrackFormat(trackIndex)
        codec = MediaCodec.createDecoderByType(trackFormat.getString(MediaFormat.KEY_MIME)!!)
        codec.configure(trackFormat, null, null, 0)
        codec.start()

        var format = PcmFormat(trackFormat)
        var samples = FloatArray(INITIAL_CAPACITY)
        var size = 0
        var interleaved = FloatArray(0)
        val info = MediaCodec.BufferInfo()
        var isInputDone = false
        var emptyPolls = 0
        var isFormatKnown = false
        while (true) {
            currentCoroutineContext().ensureActive()
            if (!isInputDone) {
                val inputIndex = codec.dequeueInputBuffer(CODEC_TIMEOUT_US)
                if (inputIndex >= 0) {
                    val sampleSize = extractor.readSampleData(codec.getInputBuffer(inputIndex)!!, 0)
                    if (sampleSize < 0) {
                        codec.queueInputBuffer(inputIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        isInputDone = true
                    } else {
                        codec.queueInputBuffer(inputIndex, 0, sampleSize, extractor.sampleTime, 0)
                        extractor.advance()
                    }
                }
            }
            val outputIndex = codec.dequeueOutputBuffer(info, CODEC_TIMEOUT_US)
            if (outputIndex >= 0) {
                emptyPolls = 0
                // 알림 없이 바로 버퍼를 주는 디코더가 있어 첫 버퍼에서도 읽는다.
                if (!isFormatKnown) {
                    format = PcmFormat(codec.getOutputFormat(outputIndex), fallback = format)
                    isFormatKnown = true
                }
                if (info.size > 0) {
                    val view = codec.getOutputBuffer(outputIndex)!!.duplicate().apply {
                        position(info.offset)
                        limit(info.offset + info.size)
                        order(ByteOrder.nativeOrder())
                    }
                    val frames = info.size / format.bytesPerSample / format.channels
                    if (size + frames > samples.size) samples = samples.copyOf(maxOf(samples.size * 2, size + frames))
                    val count = frames * format.channels
                    if (interleaved.size < count) interleaved = FloatArray(count)
                    for (i in 0 until count) interleaved[i] = format.read(view)
                    PitchNative.downmix(interleaved, frames, format.channels, samples, size)
                    size += frames
                }
                codec.releaseOutputBuffer(outputIndex, false)
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
            } else if (outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                format = PcmFormat(codec.outputFormat, fallback = format)
                isFormatKnown = true
            } else if (outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER && isInputDone) {
                // 끝 표시를 주지 않는 디코더에서 멈추지 않도록 한동안 출력이 없으면 끝낸다.
                if (++emptyPolls >= MAX_EMPTY_POLLS_AFTER_INPUT_DONE) break
            }
        }
        if (size == 0) throw Exception("음원을 디코딩하지 못했습니다.")
        return MonoPcm(samples.copyOf(size), format.sampleRate)
    } finally {
        runCatching { codec?.stop() }
        runCatching { codec?.release() }
        runCatching { extractor.release() }
    }
}

private class PcmFormat(format: MediaFormat, fallback: PcmFormat? = null) {
    val channels: Int = format.intOrNull(MediaFormat.KEY_CHANNEL_COUNT) ?: fallback?.channels ?: 1
    val sampleRate: Int = format.intOrNull(MediaFormat.KEY_SAMPLE_RATE) ?: fallback?.sampleRate ?: 44_100
    val encoding: Int = format.intOrNull(MediaFormat.KEY_PCM_ENCODING) ?: AudioFormat.ENCODING_PCM_16BIT
    val bytesPerSample: Int = when (encoding) {
        AudioFormat.ENCODING_PCM_FLOAT -> 4
        AudioFormat.ENCODING_PCM_8BIT -> 1
        else -> 2
    }

    fun read(view: java.nio.ByteBuffer): Float = when (encoding) {
        AudioFormat.ENCODING_PCM_FLOAT -> view.getFloat()
        // 8비트 PCM 은 unsigned 라 128 이 무음 기준점이다.
        AudioFormat.ENCODING_PCM_8BIT -> ((view.get().toInt() and 0xFF) - 128) / 128f
        else -> view.getShort() / 32768f
    }
}

private fun MediaFormat.intOrNull(key: String): Int? = if (containsKey(key)) getInteger(key) else null

private const val INITIAL_CAPACITY = 1 shl 20
private const val CODEC_TIMEOUT_US = 10_000L
private const val MAX_EMPTY_POLLS_AFTER_INPUT_DONE = 100
