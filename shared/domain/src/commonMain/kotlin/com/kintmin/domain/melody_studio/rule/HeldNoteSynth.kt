package com.kintmin.domain.melody_studio.rule

import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyScore
import kotlin.concurrent.Volatile

/** 놓을 때까지 이어지는 음 하나. 소리 스레드가 [render] 를 부르고, [moveTo] 와 [release] 는 다른 스레드에서 불러도 된다. */
class HeldNoteSynth(instrument: MelodyInstrument, pitch: Double, sampleRate: Int) {

    private val synth = ChipSynth(instrument.patch, notes = emptyList(), bpm = MelodyScore.DEFAULT_BPM.toDouble(), sampleRate)
    private val minFrames = sampleRate * MIN_SOUNDING_MS / 1000

    @Volatile
    private var requestedPitch = pitch

    @Volatile
    private var isReleased = false

    private var soundingPitch: Double? = null
    private var soundingFrames = 0

    /** 끊지 않고 다른 음으로 넘어간다. */
    fun moveTo(pitch: Double) {
        requestedPitch = pitch
    }

    /** 짧게 눌렀다 떼도 음을 알아들을 만큼은 낸 뒤에 놓는다. */
    fun release() {
        isReleased = true
    }

    /** 좌우를 번갈아 [out] 에 담고 담은 프레임 수를 돌려준다. 놓은 뒤 여운까지 끝나면 0 이다. */
    fun render(out: FloatArray, frameCount: Int): Int {
        // 놓기를 먼저 읽어야 놓기 직전에 옮긴 음을 빠뜨리지 않는다
        val isReleased = isReleased
        val pitch = requestedPitch
        if (pitch != soundingPitch) {
            synth.hold(pitch)
            soundingPitch = pitch
            soundingFrames = 0
        } else if (isReleased && soundingFrames >= minFrames) {
            synth.hold(null)
            if (synth.isSilent) return 0
        }
        out.fill(0f, 0, frameCount * 2)
        synth.addTo(out, frameCount, volume = 1f)
        soundingFrames += frameCount
        return frameCount
    }

    private companion object {
        const val MIN_SOUNDING_MS = 250
    }
}
