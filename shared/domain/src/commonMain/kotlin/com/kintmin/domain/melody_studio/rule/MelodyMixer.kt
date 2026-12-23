package com.kintmin.domain.melody_studio.rule

import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import kotlin.math.abs
import kotlin.math.tanh

/** 레이어를 하나의 스테레오로 섞는다. 미리듣기와 저장이 함께 쓴다. 한 스레드에서만 쓴다. */
class MelodyMixer(layers: List<MelodyNoteLayer>, bpm: Double, sampleRate: Int) {

    private class Channel(val synth: ChipSynth, val volume: Float)

    private val channels = layers
        .filterNot { it.isMuted }
        .map { Channel(ChipSynth(it.instrument.patch, it.notes, bpm, sampleRate), it.volume) }

    /** 마지막 음의 여운까지 담는 길이. */
    val lengthFrames: Long = channels.maxOfOrNull { it.synth.lengthFrames } ?: 0L

    fun seekTo(frame: Long) {
        for (channel in channels) channel.synth.seekTo(frame)
    }

    /** 좌우를 번갈아 담는 [out] 에 다음 [frameCount] 프레임을 덮어쓴다. */
    fun render(out: FloatArray, frameCount: Int) {
        out.fill(0f, 0, frameCount * 2)
        for (channel in channels) channel.synth.addTo(out, frameCount, channel.volume)
        for (i in 0 until frameCount * 2) out[i] = limit(out[i])
    }

    /** 잘라 내면 찢어지는 소리가 나므로 [KNEE] 위를 1 아래로 둥글게 누른다. */
    private fun limit(sample: Float): Float {
        val level = abs(sample)
        if (level <= KNEE) return sample
        val pressed = KNEE + (1 - KNEE) * tanh((level - KNEE) / (1 - KNEE))
        return if (sample < 0) -pressed else pressed
    }

    companion object {
        private const val KNEE = 0.8f
    }
}
