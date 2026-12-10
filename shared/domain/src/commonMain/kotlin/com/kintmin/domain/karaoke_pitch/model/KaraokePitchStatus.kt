package com.kintmin.domain.karaoke_pitch.model

sealed interface KaraokePitchStatus {

    data class Analyzed(val notes: List<PitchNote>) : KaraokePitchStatus

    /** [downloadBytes] 는 분석 전에 받아야 하는 크기. 이미 받아 두었으면 0 이다. */
    data class NotAnalyzed(val downloadBytes: Long) : KaraokePitchStatus
}
