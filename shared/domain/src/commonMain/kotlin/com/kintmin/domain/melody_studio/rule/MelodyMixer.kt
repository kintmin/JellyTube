package com.kintmin.domain.melody_studio.rule

import com.kintmin.domain.melody_studio.model.MelodyAudioLayer
import com.kintmin.domain.melody_studio.model.MelodyLayer
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.port.MelodyPcm
import kotlin.math.abs
import kotlin.math.tanh

/**
 * 레이어를 하나의 스테레오로 섞는다. 미리듣기와 저장이 함께 쓴다. 한 스레드에서만 쓴다.
 * [pcmOf] 는 섞을 때마다 불러, 재생하는 사이 열리거나 닫힌 음원이 바로 반영된다. null 이면 그 레이어만 조용하다.
 */
class MelodyMixer(
    layers: List<MelodyLayer>,
    bpm: Double,
    sampleRate: Int,
    pcmOf: (MelodyMaterial) -> MelodyPcm?,
) {
    private val audibleLayers = layers.filterNot { it.isMuted }

    private val noteChannels = audibleLayers.filterIsInstance<MelodyNoteLayer>()
        .map { ChipSynth(it.instrument.patch, it.notes, bpm, sampleRate) to it.volume }

    private val audioChannels = audibleLayers.filterIsInstance<MelodyAudioLayer>()
        .map { layer -> AudioClipSynth(layer.timeline, sampleRate) { pcmOf(layer.material) } to layer.volume }

    /** 마지막 음의 여운까지 담는 길이. */
    val lengthFrames: Long = maxOf(
        noteChannels.maxOfOrNull { (synth, _) -> synth.lengthFrames } ?: 0L,
        audioChannels.maxOfOrNull { (synth, _) -> synth.lengthFrames } ?: 0L,
    )

    fun seekTo(frame: Long) {
        for ((synth, _) in noteChannels) synth.seekTo(frame)
        for ((synth, _) in audioChannels) synth.seekTo(frame)
    }

    /** 좌우를 번갈아 담는 [out] 에 다음 [frameCount] 프레임을 덮어쓴다. */
    fun render(out: FloatArray, frameCount: Int) {
        out.fill(0f, 0, frameCount * 2)
        for ((synth, volume) in noteChannels) synth.addTo(out, frameCount, volume)
        for ((synth, volume) in audioChannels) synth.addTo(out, frameCount, volume)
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
