package com.kintmin.domain.melody_studio.model

/** 8비트 악기 하나의 음색. */
data class ChipPatch(
    val waveform: ChipWaveform,
    val attackMs: Int = 0,
    val decayMs: Int = 250,
    /** 0~15 */
    val sustain: Int = 10,
    val releaseMs: Int = 40,
    val vibratoCents: Int = 0,
    val vibratoHz: Double = 5.5,
    val vibratoDelayMs: Int = 250,
    val gainDb: Double = -5.0,
    /** -100(왼쪽)~100(오른쪽) */
    val pan: Int = 0,
)
