package com.kintmin.presentation.port.playback

import com.kintmin.domain.karaoke_pitch.model.PitchNote
import kotlin.concurrent.Volatile

/**
 * 재생기가 원곡에 더할 가이드음을 채운다. [render] 는 오디오 스레드가 부르고 [notes]·[volume] 은 메인 스레드가 바꾼다.
 * 만든 [GuideTone] 은 그때 읽은 [notes] 와 짝지어 둔다 — 만드는 사이 [notes] 가 바뀌어도 다음 [render] 가 알아본다.
 */
class GuideToneMixer {

    @Volatile
    var notes: List<PitchNote> = emptyList()

    @Volatile
    var volume: Float = 1f
        set(value) {
            field = value.coerceIn(0f, 1f)
        }

    @Volatile
    private var built: Built? = null

    val gain: Float get() = volume * GuideTone.GUIDE_MAX_GAIN

    /** 곡의 [startFrame] 번째 프레임부터 [frameCount] 개를 [out] 에 덮어쓴다. 음수 프레임은 무음이다. */
    fun render(startFrame: Long, out: FloatArray, frameCount: Int, sampleRate: Int) {
        val gain = gain
        if (gain == 0f) {
            out.fill(0f, 0, frameCount)
            return
        }
        val notes = notes
        val tone = built?.takeIf { it.notes === notes && it.sampleRate == sampleRate }
            ?: Built(notes, sampleRate, GuideTone(notes, sampleRate)).also { built = it }
        tone.guide.render(startFrame, out, frameCount)
        for (i in 0 until frameCount) out[i] *= gain
    }

    /** 원곡 없이 그 높이만 짧게 들려줄 [PREVIEW_SAMPLE_RATE] 모노 샘플. */
    fun previewSamples(midi: Int): FloatArray {
        val samples = FloatArray((PREVIEW_SAMPLE_RATE * PREVIEW_MS / 1000).toInt())
        GuideTone(listOf(PitchNote(0, PREVIEW_MS, midi)), PREVIEW_SAMPLE_RATE).render(0, samples, samples.size)
        val gain = gain
        for (i in samples.indices) samples[i] = (samples[i] * gain).coerceIn(-1f, 1f)
        return samples
    }

    private class Built(val notes: List<PitchNote>, val sampleRate: Int, val guide: GuideTone)

    companion object {
        const val PREVIEW_SAMPLE_RATE = 44_100
        const val PREVIEW_MS = 400L
    }
}
