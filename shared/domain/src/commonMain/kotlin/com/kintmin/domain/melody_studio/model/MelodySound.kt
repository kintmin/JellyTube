package com.kintmin.domain.melody_studio.model

import com.kintmin.domain.melody_studio.port.MelodyPcm

/** 레이어에 얹은 음원을 소리로 여는 진행 상태. */
sealed interface MelodySound {

    data object Preparing : MelodySound

    /** [isComplete] 가 아니면 뒤쪽은 아직 풀지 않아 무음으로 읽힌다. */
    data class Playable(val pcm: MelodyPcm, val isComplete: Boolean) : MelodySound

    /** 원본이 사라졌거나, 읽지 못하거나, 비밀 곡이 됐다. 셋을 가르면 비밀 곡이 드러난다. */
    data object Disconnected : MelodySound

    data object OutOfSpace : MelodySound
}
