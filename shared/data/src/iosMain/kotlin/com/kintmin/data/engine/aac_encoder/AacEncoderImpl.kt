package com.kintmin.data.engine.aac_encoder

import com.kintmin.data.engine.throwingNSError
import com.kintmin.data.engine.use
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.get
import kotlinx.cinterop.set
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import platform.AVFAudio.AVAudioFile
import platform.AVFAudio.AVAudioPCMBuffer
import platform.AVFAudio.AVAudioPCMFormatFloat32
import platform.AVFAudio.AVAudioQualityHigh
import platform.AVFAudio.AVEncoderAudioQualityKey
import platform.AVFAudio.AVFormatIDKey
import platform.AVFAudio.AVNumberOfChannelsKey
import platform.AVFAudio.AVSampleRateKey
import platform.CoreAudioTypes.kAudioFormatMPEG4AAC
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL

@OptIn(ExperimentalForeignApi::class)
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
            deleteFile(outputFileFullPath)
            throw e
        } catch (e: Exception) {
            deleteFile(outputFileFullPath)
            Result.failure(e)
        }
    }

    private suspend fun write(
        outputFileFullPath: String,
        sampleRate: Int,
        frameCount: Long,
        render: (out: FloatArray, frameCount: Int) -> Unit,
    ) {
        openForWriting(outputFileFullPath, sampleRate).use { file ->
            val buffer = AVAudioPCMBuffer(pCMFormat = file.processingFormat, frameCapacity = CHUNK_FRAMES.toUInt())
            val left = buffer.floatChannelData!![0]!!
            val right = buffer.floatChannelData!![1]!!
            val samples = FloatArray(CHUNK_FRAMES * 2)
            var writtenFrames = 0L
            while (writtenFrames < frameCount) {
                currentCoroutineContext().ensureActive()
                val chunkFrames = minOf(CHUNK_FRAMES.toLong(), frameCount - writtenFrames).toInt()
                render(samples, chunkFrames)
                for (i in 0 until chunkFrames) {
                    left[i] = samples[i * 2]
                    right[i] = samples[i * 2 + 1]
                }
                buffer.setFrameLength(chunkFrames.toUInt())
                throwingNSError("음원을 쓰지 못했습니다.") { error -> file.writeFromBuffer(buffer, error = error) }
                writtenFrames += chunkFrames
            }
        }
    }

    private fun openForWriting(fileFullPath: String, sampleRate: Int): AVAudioFile =
        throwingNSError("음원 파일을 만들지 못했습니다.") { error ->
            AVAudioFile(
                forWriting = NSURL.fileURLWithPath(fileFullPath),
                settings = mapOf<Any?, Any?>(
                    AVFormatIDKey to kAudioFormatMPEG4AAC,
                    AVSampleRateKey to sampleRate.toDouble(),
                    AVNumberOfChannelsKey to 2,
                    AVEncoderAudioQualityKey to AVAudioQualityHigh,
                ),
                commonFormat = AVAudioPCMFormatFloat32,
                interleaved = false,
                error = error,
            )
        }

    private fun deleteFile(fileFullPath: String) {
        NSFileManager.defaultManager.removeItemAtPath(fileFullPath, error = null)
    }

    private companion object {
        const val CHUNK_FRAMES = 16_384
    }
}
