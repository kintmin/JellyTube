package com.kintmin.domain.ear_training.model

/** 받아 적는 드럼. [midi] 는 멜로디 만들기의 드럼 줄과 같은 소리를 고른다. */
enum class RhythmDrum(val midi: Int) {
    SNARE(38),
    KICK(36),
}
