package com.kintmin.jellytube.karaoke_player

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.AudioProcessor.UnhandledAudioFormatException
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.kintmin.domain.karaoke_pitch.model.PitchNote
import com.kintmin.presentation.port.model.GuideTone
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * 디코딩된 원곡 PCM 에 가이드음을 더한다. 같은 버퍼에 섞으므로 출력 지연과 상관없이 박자가 맞는다.
 * 재생 스레드가 부르고, [notes]·[volume]·[originalVolume] 은 메인 스레드가 바꾼다.
 * 원곡 볼륨을 플레이어 볼륨으로 줄이면 섞은 뒤라 가이드음까지 같이 줄어든다.
 */
@OptIn(UnstableApi::class)
internal class GuideToneAudioProcessor : BaseAudioProcessor() {

    @Volatile
    var notes: List<PitchNote> = emptyList()
        set(value) {
            field = value
            guide = null
        }

    @Volatile
    var volume: Float = DEFAULT_VOLUME

    @Volatile
    var originalVolume: Float = DEFAULT_VOLUME

    @Volatile
    private var guide: GuideTone? = null

    val guideGain: Float get() = volume * GUIDE_MAX_GAIN

    /** 지금 들어오는 입력의 첫 프레임이 곡의 몇 번째 프레임인지. */
    private var positionFrame = 0L
    private var scratch = FloatArray(0)

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT && inputAudioFormat.encoding != C.ENCODING_PCM_FLOAT) {
            throw UnhandledAudioFormatException(inputAudioFormat)
        }
        guide = null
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
        val gain = guideGain
        val originalGain = originalVolume
        val tone = guide ?: GuideTone(notes, format.sampleRate).also { guide = it }
        if (gain > 0f) tone.render(positionFrame, scratch, frames) else scratch.fill(0f, 0, frames)

        val input = inputBuffer.order(ByteOrder.nativeOrder())
        val output = replaceOutputBuffer(size)
        for (frame in 0 until frames) {
            val add = scratch[frame] * gain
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

        /** [GuideTone.AMPLITUDE] 0.18 은 마스터링된 원곡에 묻힌다. 최대에서 진폭 약 0.72 까지 올린다. */
        const val GUIDE_MAX_GAIN = 4f
    }
}
