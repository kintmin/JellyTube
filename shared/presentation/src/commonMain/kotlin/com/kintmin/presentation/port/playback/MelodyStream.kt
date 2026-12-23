package com.kintmin.presentation.port.playback

import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.domain.melody_studio.port.MelodyPcm
import com.kintmin.domain.melody_studio.rule.MelodyMixer
import kotlin.concurrent.Volatile

/** 재생기의 소리 스레드가 [render] 로 출력 버퍼를 이어 채운다. [setScore] 는 다른 스레드에서 불러도 된다. */
class MelodyStream(
    score: MelodyScore,
    startAtMs: Long,
    private val pcmOf: (MelodyMaterial) -> MelodyPcm?,
) {

    @Volatile
    private var requested = score
    private var current = score
    private var frame = startAtMs * SAMPLE_RATE / 1000
    private var mixer = mixerOf(score)

    fun setScore(score: MelodyScore) {
        requested = score
    }

    /** 좌우를 번갈아 [out] 에 담고 담은 프레임 수를 돌려준다. 끝까지 갔으면 0 이다. */
    fun render(out: FloatArray, frameCount: Int): Int {
        val score = requested
        if (score !== current) {
            current = score
            mixer = mixerOf(score)
        }
        val count = minOf(frameCount.toLong(), mixer.lengthFrames - frame).coerceAtLeast(0).toInt()
        if (count > 0) mixer.render(out, count)
        frame += count
        return count
    }

    private fun mixerOf(score: MelodyScore) =
        MelodyMixer(score.layers, score.bpm.toDouble(), SAMPLE_RATE) { pcmOf(it)?.let(::QuietPcm) }.also { it.seekTo(frame) }

    companion object {
        const val SAMPLE_RATE = 48_000

        fun ofNote(instrument: MelodyInstrument, midi: Int): MelodyStream {
            val note = MelodyNote(startTick = 0, lengthTick = MelodyNote.TICKS_PER_BEAT / 2, midi = midi)
            return MelodyStream(MelodyScore(layers = listOf(MelodyNoteLayer(instrument, listOf(note)))), startAtMs = 0, pcmOf = { null })
        }
    }
}

/** 재생하는 사이 음원이 닫히면 소리 스레드가 죽지 않고 그 레이어만 조용해진다. 저장은 빠진 소리를 알아야 하므로 감싸지 않는다. */
private class QuietPcm(private val pcm: MelodyPcm) : MelodyPcm {

    override val sampleRate: Int get() = pcm.sampleRate

    override val durationMs: Long get() = pcm.durationMs

    override fun read(startFrame: Long, out: FloatArray, frameCount: Int) {
        runCatching { pcm.read(startFrame, out, frameCount) }.onFailure { out.fill(0f, 0, frameCount * 2) }
    }
}
