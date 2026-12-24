package com.kintmin.domain.ear_training.model

/** 들린 음을 건반에서 고르는 테스트. */
enum class PitchTest(val isRelative: Boolean, val noteCount: Int) {
    ABSOLUTE_NOTE(isRelative = false, noteCount = 1),
    ABSOLUTE_CHORD(isRelative = false, noteCount = 3),
    RELATIVE_NOTE(isRelative = true, noteCount = 1),
    RELATIVE_CHORD(isRelative = true, noteCount = 3),
    ;

    val isChord: Boolean get() = noteCount > 1
}
