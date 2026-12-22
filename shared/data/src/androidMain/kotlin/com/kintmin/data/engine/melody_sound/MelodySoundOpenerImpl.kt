package com.kintmin.data.engine.melody_sound

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import com.kintmin.data.local_file.setAudioSource
import com.kintmin.domain.melody_studio.model.MelodySound
import com.kintmin.domain.melody_studio.port.MelodyPcm
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import java.util.concurrent.atomic.AtomicLong

/** 음원을 임시 파일에 풀어 두고 읽는다. 푸는 동안에도 이미 풀린 앞쪽은 읽힌다. */
internal class MelodySoundOpenerImpl(private val context: Context) : MelodySoundOpener {

    /** 동시에 열 수 있는 디코더 수는 기기마다 다르고 보장되지 않는다. */
    private val decoders = Semaphore(MAX_DECODERS)

    /** 풀고 있는 음원들이 앞으로 더 쓸 양. 저마다 남은 공간만 보면 함께 풀다가 바닥난다. */
    private val pendingBytes = AtomicLong()

    override fun open(location: String): Flow<MelodySound> = flow {
        emit(MelodySound.Preparing)
        val file = File.createTempFile("melody", ".pcm", context.cacheDir)
        RandomAccessFile(file, "rw").channel.use { channel ->
            // 연 파일은 이름을 지워도 닫을 때까지 읽고 쓸 수 있다. 앱이 강제로 종료돼도 남지 않는다.
            file.delete()
            while (true) {
                val requiredBytes = decoders.withPermit { decode(location, channel) } ?: awaitCancellation()
                channel.truncate(0)
                emit(MelodySound.OutOfSpace)
                do delay(SPACE_POLL_MS) while (!hasSpaceFor(requiredBytes))
            }
        }
    }.flowOn(Dispatchers.IO)

    /** 끝까지 풀면 null, 자리가 모자라면 필요한 양. */
    private suspend fun FlowCollector<MelodySound>.decode(location: String, channel: FileChannel): Long? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        var reservedBytes = 0L
        try {
            extractor.setAudioSource(context, location)
            val trackIndex = (0 until extractor.trackCount).firstOrNull { index ->
                extractor.getTrackFormat(index).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
            } ?: throw Exception("오디오 트랙을 찾을 수 없습니다.")
            extractor.selectTrack(trackIndex)
            val trackFormat = extractor.getTrackFormat(trackIndex)
            codec = MediaCodec.createDecoderByType(trackFormat.getString(MediaFormat.KEY_MIME)!!)
            codec.configure(trackFormat, null, null, 0)
            codec.start()

            val durationUs = trackFormat.longOrNull(MediaFormat.KEY_DURATION) ?: 0
            var pcm: FilePcm? = null
            var requiredBytes = 0L
            var checkedBytes = 0L
            val info = MediaCodec.BufferInfo()
            var isInputDone = false
            var emptyPolls = 0
            while (true) {
                currentCoroutineContext().ensureActive()
                // 빈 입력 버퍼를 모두 채워 두어야 디코더가 쉬지 않는다.
                while (!isInputDone) {
                    val inputIndex = codec.dequeueInputBuffer(0)
                    if (inputIndex < 0) break
                    isInputDone = !feed(codec, inputIndex, extractor)
                }
                val outputIndex = codec.dequeueOutputBuffer(info, CODEC_TIMEOUT_US)
                if (outputIndex >= 0) {
                    emptyPolls = 0
                    if (info.size > 0) {
                        val format = codec.getOutputFormat(outputIndex)
                        if (pcm == null) {
                            pcm = FilePcm(channel, format)
                            requiredBytes = pcm.bytesFor(durationUs)
                            if (!reserve(requiredBytes)) return requiredBytes
                            reservedBytes = requiredBytes
                            emit(MelodySound.Playable(pcm, isComplete = false))
                        } else if (!pcm.matches(format)) {
                            throw Exception("도중에 형식이 바뀌는 음원은 읽을 수 없습니다.")
                        }
                        val buffer = codec.getOutputBuffer(outputIndex)!!
                        buffer.position(info.offset).limit(info.offset + info.size)
                        try {
                            while (buffer.hasRemaining()) channel.write(buffer)
                        } catch (_: IOException) {
                            return maxOf(requiredBytes, channel.size())
                        }
                        val written = minOf(info.size.toLong(), reservedBytes)
                        reservedBytes -= written
                        pendingBytes.addAndGet(-written)
                        // 길이를 모르거나 잘못 적힌 음원, 다른 앱이 쓰는 양은 미리 알 수 없다.
                        if (channel.size() - checkedBytes >= SPACE_CHECK_BYTES) {
                            checkedBytes = channel.size()
                            if (context.cacheDir.usableSpace < SPARE_BYTES) return maxOf(requiredBytes, checkedBytes)
                        }
                    }
                    codec.releaseOutputBuffer(outputIndex, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
                } else if (outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER && isInputDone) {
                    // 끝 표시를 주지 않는 디코더에서 멈추지 않도록 한동안 출력이 없으면 끝낸다.
                    if (++emptyPolls < MAX_EMPTY_POLLS_AFTER_INPUT_DONE) continue
                    // 느려서 멈춘 것이면 뒤쪽 소리가 빠진다.
                    if ((pcm?.durationMs ?: 0) < durationUs / 1000 - MAX_MISSING_TAIL_MS) throw Exception("음원을 끝까지 풀지 못했습니다.")
                    break
                }
            }
            emit(MelodySound.Playable(pcm ?: throw Exception("음원을 디코딩하지 못했습니다."), isComplete = true))
            return null
        } finally {
            pendingBytes.addAndGet(-reservedBytes)
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    /** 다 넣었으면 false. */
    private fun feed(codec: MediaCodec, inputIndex: Int, extractor: MediaExtractor): Boolean {
        val sampleSize = extractor.readSampleData(codec.getInputBuffer(inputIndex)!!, 0)
        if (sampleSize < 0) {
            codec.queueInputBuffer(inputIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
            return false
        }
        codec.queueInputBuffer(inputIndex, 0, sampleSize, extractor.sampleTime, 0)
        extractor.advance()
        return true
    }

    private fun reserve(bytes: Long): Boolean = synchronized(pendingBytes) {
        hasSpaceFor(bytes).also { if (it) pendingBytes.addAndGet(bytes) }
    }

    private fun hasSpaceFor(bytes: Long): Boolean = context.cacheDir.usableSpace - pendingBytes.get() - bytes >= SPARE_BYTES

    private companion object {
        const val MAX_DECODERS = 4
        const val CODEC_TIMEOUT_US = 10_000L
        const val MAX_EMPTY_POLLS_AFTER_INPUT_DONE = 100
        const val MAX_MISSING_TAIL_MS = 1_000L
        const val SPACE_POLL_MS = 2_000L
        const val SPACE_CHECK_BYTES = 8L * 1024 * 1024

        /** 저장 공간을 끝까지 쓰면 DB 와 다른 앱의 쓰기까지 실패한다. */
        const val SPARE_BYTES = 200L * 1024 * 1024
    }
}

private class FilePcm(private val channel: FileChannel, format: MediaFormat) : MelodyPcm {

    override val sampleRate: Int = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
    private val channelCount = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
    private val encoding = encodingOf(format)
    override val durationMs: Long get() = channel.size() / bytesPerFrame * 1000 / sampleRate
    private val bytesPerFrame = channelCount * when (encoding) {
        AudioFormat.ENCODING_PCM_16BIT -> 2
        AudioFormat.ENCODING_PCM_FLOAT -> 4
        AudioFormat.ENCODING_PCM_8BIT -> 1
        else -> throw Exception("지원하지 않는 PCM 형식입니다: $encoding")
    }

    fun matches(format: MediaFormat): Boolean = format.getInteger(MediaFormat.KEY_SAMPLE_RATE) == sampleRate &&
        format.getInteger(MediaFormat.KEY_CHANNEL_COUNT) == channelCount && encodingOf(format) == encoding

    fun bytesFor(durationUs: Long): Long = durationUs * sampleRate / 1_000_000 * bytesPerFrame

    override fun read(startFrame: Long, out: FloatArray, frameCount: Int) {
        out.fill(0f, 0, frameCount * 2)
        val skipped = (-startFrame).coerceIn(0, frameCount.toLong()).toInt()
        val bytes = ByteBuffer.allocate((frameCount - skipped) * bytesPerFrame).order(ByteOrder.nativeOrder())
        val position = (startFrame + skipped) * bytesPerFrame
        while (bytes.hasRemaining()) {
            if (channel.read(bytes, position + bytes.position()) < 0) break
        }
        bytes.flip()
        val frames = bytes.remaining() / bytesPerFrame
        val samples = FloatArray(frames * channelCount) {
            when (encoding) {
                AudioFormat.ENCODING_PCM_FLOAT -> bytes.getFloat()
                // 8비트 PCM 은 unsigned 라 128 이 무음 기준점이다.
                AudioFormat.ENCODING_PCM_8BIT -> ((bytes.get().toInt() and 0xFF) - 128) / 128f
                else -> bytes.getShort() / 32768f
            }
        }
        writeStereo(samples, channelCount, frames, out, skipped)
    }
}

private fun encodingOf(format: MediaFormat): Int =
    if (format.containsKey(MediaFormat.KEY_PCM_ENCODING)) format.getInteger(MediaFormat.KEY_PCM_ENCODING) else AudioFormat.ENCODING_PCM_16BIT

private fun MediaFormat.longOrNull(key: String): Long? = if (containsKey(key)) getLong(key) else null
