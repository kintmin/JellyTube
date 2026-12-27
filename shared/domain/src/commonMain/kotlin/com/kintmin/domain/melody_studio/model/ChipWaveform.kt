package com.kintmin.domain.melody_studio.model

enum class ChipWaveform {
    PULSE_12,
    PULSE_25,
    PULSE_50,
    TRIANGLE,
    NOISE,
    NOISE_METALLIC,

    /** 음 높이가 악기를 고른다: 36 킥, 38 스네어, 42 닫힌 하이햇, 46 열린 하이햇, 49 크래시, 그 밖은 탐. */
    DRUM_KIT,
}
