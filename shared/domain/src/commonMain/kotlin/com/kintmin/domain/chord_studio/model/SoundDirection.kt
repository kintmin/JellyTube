package com.kintmin.domain.chord_studio.model

/** 앞 화음에서 넘어가며 맨 윗소리가 움직이는 쪽. */
enum class SoundDirection {
    UP,
    DOWN,
    ;

    internal fun leads(from: Int, to: Int): Boolean = if (this == UP) to > from else to < from
}
