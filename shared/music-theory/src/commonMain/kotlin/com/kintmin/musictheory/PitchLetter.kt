package com.kintmin.musictheory

/** 도에서 시까지. [semitones] 는 도에서 잰 건반 거리다. */
enum class PitchLetter(val semitones: Int) {
    C(0),
    D(2),
    E(4),
    F(5),
    G(7),
    A(9),
    B(11),
}
