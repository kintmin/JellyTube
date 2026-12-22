package com.kintmin.domain.melody_studio.model

import com.kintmin.domain.audio_edit.model.AudioEditTimeline

/** 음원 하나를 자르고 옮겨 놓은 레이어. */
data class MelodyAudioLayer(
    val material: MelodyMaterial,
    val timeline: AudioEditTimeline,
    override val volume: Float = 1f,
    override val isMuted: Boolean = false,
) : MelodyLayer {
    override val hasSound: Boolean get() = timeline.hasAudio
}
