package com.kintmin.domain.karaoke_pitch.model

/** [hopMs] 간격의 프레임마다 노래 음정(Hz)을 담는다. 목소리가 없는 프레임은 0 이다. */
class PitchTrack(
    val f0Hz: FloatArray,
    val hopMs: Int,
)
