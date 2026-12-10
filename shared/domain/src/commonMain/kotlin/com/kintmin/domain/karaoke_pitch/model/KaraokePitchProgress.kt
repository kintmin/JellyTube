package com.kintmin.domain.karaoke_pitch.model

sealed interface KaraokePitchProgress {

    /** 분석 엔진과 모델을 받는 중. [fraction] 은 둘을 합친 0..1 이다. */
    data class Downloading(val fraction: Float) : KaraokePitchProgress

    data object Decoding : KaraokePitchProgress

    data class Analyzing(val done: Int, val total: Int) : KaraokePitchProgress

    data class Done(val notes: List<PitchNote>) : KaraokePitchProgress
}
