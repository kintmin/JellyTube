package com.kintmin.domain.melody_studio.model

/**
 * 고르는 목록에 이 차례로 보인다. 이름이 그대로 저장되므로 있던 것의 이름을 바꾸면 만들던 프로젝트를 읽지 못한다. [patch] 는
 * 8비트 악기만 갖는다.
 */
enum class MelodyInstrument(val patch: ChipPatch?) {
    PIANO(patch = null),
    LEAD(
        ChipPatch(
            waveform = ChipWaveform.PULSE_25,
            decayMs = 450, sustain = 9, releaseMs = 50,
            vibratoCents = 22, vibratoHz = 6.0, vibratoDelayMs = 200,
        ),
    ),
    SOFT_LEAD(ChipPatch(waveform = ChipWaveform.PULSE_50, decayMs = 450, sustain = 9, releaseMs = 50)),
    PURE_LEAD(ChipPatch(waveform = ChipWaveform.TRIANGLE, decayMs = 1, sustain = 15, releaseMs = 12, gainDb = -4.0)),
    ARPEGGIO(ChipPatch(waveform = ChipWaveform.PULSE_12, decayMs = 110, sustain = 3, releaseMs = 20, pan = -20)),
    BASS(ChipPatch(waveform = ChipWaveform.PULSE_50, decayMs = 1, sustain = 15, releaseMs = 12, gainDb = -7.0)),
    BASS_GUITAR(patch = null),
    DRUMS(ChipPatch(waveform = ChipWaveform.DRUM_KIT)),

    /** 킥과 스네어만 있다. */
    ACOUSTIC_DRUMS(patch = null),
    ;

    val isDrums: Boolean get() = this == DRUMS || this == ACOUSTIC_DRUMS

    val isBass: Boolean get() = this == BASS || this == BASS_GUITAR
}
