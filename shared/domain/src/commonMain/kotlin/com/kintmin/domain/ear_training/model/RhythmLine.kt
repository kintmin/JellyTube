package com.kintmin.domain.ear_training.model

/** 받아 적는 격자의 한 줄. [drumMidi] 는 멜로디 만들기의 드럼 줄과 같은 소리를 고른다. 드럼이 아니면 null 이다. */
enum class RhythmLine(val drumMidi: Int?) {
    MELODY(null),
    SNARE(38),
    KICK(36),
}
