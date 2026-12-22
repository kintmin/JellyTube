package com.kintmin.data.engine.aac_encoder

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteOrder

internal class AacEncoderImpl : AacEncoder {

    override suspend fun encode(
        outputFileFullPath: String,
        sampleRate: Int,
        frameCount: Long,
        render: (out: FloatArray, frameCount: Int) -> Unit,
    ): Result<Unit> = withContext(Dispatchers.Default) {
        try {
            write(outputFileFullPath, sampleRate, frameCount, render)
            Result.success(Unit)
        } catch (e: CancellationException) {
            File(outputFileFullPath).delete()
            throw e
        } catch (e: Exception) {
            File(outputFileFullPath).delete()
            Result.failure(e)
        }
    }

    private suspend fun write(
        outputFileFullPath: String,
        sampleRate: Int,
        frameCount: Long,
        render: (out: FloatArray, frameCount: Int) -> Unit,
    ) {
        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, CHANNEL_COUNT).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, BIT_RATE)
        }
        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        var muxer: MediaMuxer? = null
        try {
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()
            muxer = MediaMuxer(outputFileFullPath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            pump(codec, muxer, sampleRate, frameCount, render)
            // 여기서 실패하면 길이 정보가 없는 파일이라 저장도 실패여야 한다.
            muxer.stop()
        } finally {
            muxer?.release()
            codec.release()
        }
    }

    private suspend fun pump(
        codec: MediaCodec,
        muxer: MediaMuxer,
        sampleRate: Int,
        frameCount: Long,
        render: (out: FloatArray, frameCount: Int) -> Unit,
    ) {
        val info = MediaCodec.BufferInfo()
        var samples = FloatArray(0)
        var writtenFrames = 0L
        var isInputDone = false
        var trackIndex = -1

        while (true) {
            currentCoroutineContext().ensureActive()
            if (!isInputDone) {
                val index = codec.dequeueInputBuffer(TIMEOUT_US)
                if (index >= 0) {
                    val buffer = codec.getInputBuffer(index)!!.order(ByteOrder.nativeOrder())
                    val chunkFrames = minOf((buffer.remaining() / BYTES_PER_FRAME).toLong(), frameCount - writtenFrames).toInt()
                    if (samples.size < chunkFrames * CHANNEL_COUNT) samples = FloatArray(chunkFrames * CHANNEL_COUNT)
                    render(samples, chunkFrames)
                    val shorts = buffer.asShortBuffer()
                    for (i in 0 until chunkFrames * CHANNEL_COUNT) shorts.put((samples[i] * Short.MAX_VALUE).toInt().toShort())

                    val presentationTimeUs = writtenFrames * 1_000_000 / sampleRate
                    writtenFrames += chunkFrames
                    isInputDone = writtenFrames == frameCount
                    codec.queueInputBuffer(
                        index, 0, chunkFrames * BYTES_PER_FRAME, presentationTimeUs,
                        if (isInputDone) MediaCodec.BUFFER_FLAG_END_OF_STREAM else 0,
                    )
                }
            }

            val index = codec.dequeueOutputBuffer(info, TIMEOUT_US)
            if (index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                trackIndex = muxer.addTrack(codec.outputFormat)
                muxer.start()
            } else if (index >= 0) {
                val isConfig = info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0
                if (!isConfig && info.size > 0) muxer.writeSampleData(trackIndex, codec.getOutputBuffer(index)!!, info)
                codec.releaseOutputBuffer(index, false)
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return
            }
        }
    }

    private companion object {
        const val CHANNEL_COUNT = 2
        const val BYTES_PER_FRAME = CHANNEL_COUNT * Short.SIZE_BYTES
        const val BIT_RATE = 192_000
        const val TIMEOUT_US = 10_000L
    }
}
