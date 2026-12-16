package com.kintmin.jellytube.adapter.exoplayer

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.AudioProcessor.UnhandledAudioFormatException
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.kintmin.presentation.port.playback.GuideToneMixer
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * 디코딩된 원곡 PCM 에 가이드음을 더한다. 같은 버퍼에 섞으므로 출력 지연과 상관없이 박자가 맞는다.
 * 재생 스레드가 부르고, [guide]·[originalVolume] 은 메인 스레드가 바꾼다.
 * 원곡 볼륨을 플레이어 볼륨으로 줄이면 섞은 뒤라 가이드음까지 같이 줄어든다.
 */
@OptIn(UnstableApi::class)
internal class GuideToneAudioProcessor(private val guide: GuideToneMixer) : BaseAudioProcessor() {

    @Volatile
    var originalVolume: Float = DEFAULT_VOLUME

    /** 지금 들어오는 입력의 첫 프레임이 곡의 몇 번째 프레임인지. */
    private var positionFrame = 0L
    private var scratch = FloatArray(0)

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT && inputAudioFormat.encoding != C.ENCODING_PCM_FLOAT) {
            throw UnhandledAudioFormatException(inputAudioFormat)
        }
        return inputAudioFormat
    }

    override fun onFlush(streamMetadata: AudioProcessor.StreamMetadata) {
        val offsetUs = streamMetadata.positionOffsetUs.takeIf { it != C.TIME_UNSET } ?: 0L
        positionFrame = offsetUs * inputAudioFormat.sampleRate / 1_000_000
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val size = inputBuffer.remaining()
        if (size == 0) return
        val format = inputAudioFormat
        val frames = size / format.bytesPerFrame
        if (scratch.size < frames) scratch = FloatArray(frames)
        val originalGain = originalVolume
        guide.render(positionFrame, scratch, frames, format.sampleRate)

        val input = inputBuffer.order(ByteOrder.nativeOrder())
        val output = replaceOutputBuffer(size)
        for (frame in 0 until frames) {
            val add = scratch[frame]
            repeat(format.channelCount) {
                if (format.encoding == C.ENCODING_PCM_FLOAT) {
                    output.putFloat((input.getFloat() * originalGain + add).coerceIn(-1f, 1f))
                } else {
                    val mixed = input.getShort() / SHORT_SCALE * originalGain + add
                    output.putShort((mixed.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort())
                }
            }
        }
        output.flip()
        positionFrame += frames
    }

    private companion object {
        const val SHORT_SCALE = 32768f
        const val DEFAULT_VOLUME = 1f
    }
}
