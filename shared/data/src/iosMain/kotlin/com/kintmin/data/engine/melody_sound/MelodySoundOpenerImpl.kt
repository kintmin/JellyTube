package com.kintmin.data.engine.melody_sound

import com.kintmin.data.engine.throwingNSError
import com.kintmin.data.engine.use
import com.kintmin.domain.melody_studio.model.MelodySound
import com.kintmin.domain.melody_studio.port.MelodyPcm
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.get
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import platform.AVFAudio.AVAudioFile
import platform.AVFAudio.AVAudioPCMBuffer
import platform.Foundation.NSLock
import platform.Foundation.NSURL

/** `AVAudioFile` 이 압축된 파일의 원하는 자리를 바로 읽어 임시 파일이 없다. */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal class MelodySoundOpenerImpl : MelodySoundOpener {

    override fun open(location: String): Flow<MelodySound> = flow {
        val file = throwingNSError("음원을 열지 못했습니다.") { error ->
            AVAudioFile(forReading = NSURL.fileURLWithPath(location), error = error)
        }
        file.use {
            val pcm = AudioFilePcm(it)
            try {
                emit(MelodySound.Playable(pcm, isComplete = true))
                awaitCancellation()
            } finally {
                pcm.close()
            }
        }
    }.flowOn(Dispatchers.IO)
}

/** 화면의 재생과 곡 저장이 한 파일을 함께 읽을 수 있어 자리를 옮기고 읽는 동안 잠근다. */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private class AudioFilePcm(private val file: AVAudioFile) : MelodyPcm {

    private val channelCount = file.processingFormat.channelCount.toInt()
    private val buffer = AVAudioPCMBuffer(pCMFormat = file.processingFormat, frameCapacity = BLOCK_FRAMES)
    private val lock = NSLock()

    /** [block] 에 담긴 첫 프레임. 읽을 때마다 앞뒤로 조금씩 겹치므로 덩이째 읽어 두고 나눠 준다. */
    private var blockStart = 0L
    private var blockFrames = 0
    private val block = FloatArray(BLOCK_FRAMES.toInt() * 2)
    private var isClosed = false

    /** `length` 는 추정값일 수 있어, 그 앞에서 소리가 끝나면 끝난 자리로 고친다. */
    private var endFrame = file.length

    override val sampleRate: Int = file.processingFormat.sampleRate.toInt()

    override val durationMs: Long get() = locked { endFrame * 1000 / sampleRate }

    override fun read(startFrame: Long, out: FloatArray, frameCount: Int) = locked {
        check(!isClosed) { "닫힌 음원입니다." }
        out.fill(0f, 0, frameCount * 2)
        var frame = maxOf(startFrame, 0)
        while (frame < minOf(startFrame + frameCount, endFrame)) {
            if (frame !in blockStart until blockStart + blockFrames) load(frame)
            val from = (frame - blockStart).toInt()
            if (blockFrames == 0) break
            val count = minOf(startFrame + frameCount - frame, (blockFrames - from).toLong()).toInt()
            block.copyInto(out, ((frame - startFrame) * 2).toInt(), from * 2, (from + count) * 2)
            frame += count
        }
    }

    fun close() = locked { isClosed = true }

    private fun load(frame: Long) {
        blockFrames = 0
        if (file.framePosition != frame) file.framePosition = frame
        val count = minOf(BLOCK_FRAMES.toLong(), endFrame - frame).toUInt()
        throwingNSError("음원을 읽지 못했습니다.") { error -> file.readIntoBuffer(buffer, frameCount = count, error = error) }
        val frames = buffer.frameLength.toInt()
        if (frames == 0) {
            endFrame = frame
            return
        }
        val channels = buffer.floatChannelData!!
        val samples = FloatArray(frames * channelCount) { channels[it % channelCount]!![it / channelCount] }
        writeStereo(samples, channelCount, frames, block, 0)
        blockStart = frame
        blockFrames = frames
    }

    private inline fun <T> locked(action: () -> T): T {
        lock.lock()
        try {
            return action()
        } finally {
            lock.unlock()
        }
    }

    private companion object {
        const val BLOCK_FRAMES = 8_192u
    }
}
