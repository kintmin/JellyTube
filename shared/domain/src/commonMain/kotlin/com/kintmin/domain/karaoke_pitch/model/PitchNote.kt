package com.kintmin.domain.karaoke_pitch.model

/** 노래 음정을 반음 단위로 끊은 음표 하나. [midi] 는 69 가 A4(440Hz) 다. */
data class PitchNote(
    val startMs: Long,
    val endMs: Long,
    val midi: Int,
)
