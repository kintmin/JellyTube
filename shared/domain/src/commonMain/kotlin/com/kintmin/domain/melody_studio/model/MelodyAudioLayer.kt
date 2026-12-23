package com.kintmin.domain.melody_studio.model

import com.kintmin.domain.audio_edit.model.AudioEditPart
import com.kintmin.domain.audio_edit.model.AudioEditTimeline

/** 음원 하나를 자르고 옮겨 놓은 레이어. */
data class MelodyAudioLayer(
    val material: MelodyMaterial,
    val timeline: AudioEditTimeline,
    override val volume: Float = 1f,
    override val isMuted: Boolean = false,
) : MelodyLayer {
    override val hasSound: Boolean get() = timeline.hasAudio

    /** 쓰는 구간이 길이가 [durationMs] 인 음원을 넘는다. 같은 음원도 재는 방법에 따라 길이가 조금씩 다르다. */
    fun exceeds(durationMs: Long): Boolean =
        timeline.toParts().any { it is AudioEditPart.Audio && it.endMs > durationMs + DURATION_TOLERANCE_MS }

    /** 레이어는 마지막 조각에서 끝난다. 남겨 두면 조각을 줄여도 곡 끝에 고칠 수 없는 무음이 붙는다. */
    fun arranged(timeline: AudioEditTimeline): MelodyAudioLayer =
        copy(timeline = timeline.withEnd(timeline.clips.lastOrNull()?.positionEndMs ?: 0))

    /** 배치를 음원의 새 길이에 맞춘다. 남는 소리가 없으면 음원 전체를 처음부터 놓는다. */
    fun fittedTo(durationMs: Long): MelodyAudioLayer {
        val fitted = arranged(timeline.clampTo(durationMs))
        return if (fitted.hasSound) fitted else copy(timeline = AudioEditTimeline.initial(durationMs, GUARANTEED_END_MS))
    }

    companion object {
        /** 짧은 효과음도 이만큼 뒤까지 옮길 수 있다. */
        const val GUARANTEED_END_MS = 10 * 60_000L
        private const val DURATION_TOLERANCE_MS = 1_000L

        fun initial(material: MelodyMaterial, durationMs: Long) =
            MelodyAudioLayer(material, AudioEditTimeline.initial(durationMs, GUARANTEED_END_MS))
    }
}
