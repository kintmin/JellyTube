package com.kintmin.domain.chord_studio.model

/** 이미 찍은 음표를 통째로 바꾸는 법. */
enum class NoteVariation {
    /** 위아래를 뒤집는다. */
    INVERSION,

    /** 앞뒤를 뒤집는다. */
    RETROGRADE,

    /** 두 배 빠르게 두 번 부른다. */
    DIMINUTION,

    /** 앞 절반만 두 배 느리게 부른다. */
    AUGMENTATION,
    ORNAMENTED,

    /** 여린 자리의 음을 덜어 낸다. */
    THINNED,
    FITTED_TO_CHORDS,
    OCTAVE_UP,
    OCTAVE_DOWN,
    STACCATO,
    LEGATO,

    /** 함께 시작하는 음 가운데 가장 높은 것만 남긴다. */
    TOP_ONLY,
    BOTTOM_ONLY,
}
