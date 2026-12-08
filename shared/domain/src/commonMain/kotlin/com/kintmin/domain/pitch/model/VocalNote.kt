package com.kintmin.domain.pitch.model

/** 노래방 화면의 막대 하나. [midi] 는 A4(440Hz) = 69 인 반음 번호다. */
data class VocalNote(
    val startMs: Long,
    val endMs: Long,
    val midi: Int,
)
