package com.kintmin.domain.ear_training.model

/** 한 리듬에서 가장 두드러진 것. 박은 0부터 센다. */
sealed interface RhythmFeature {

    /** [beats] 의 박과 그 다음 박 사이에서 울린다. */
    data class Offbeat(val beats: List<Int>) : RhythmFeature

    /** [beats] 를 비우고 그 바로 앞에서 울린다. */
    data class Syncopation(val beats: List<Int>) : RhythmFeature

    /** [beats] 를 넷으로 나눠 모두 울린다. */
    data class Sixteenths(val beats: List<Int>) : RhythmFeature

    /** 스네어가 둘째 박과 넷째 박에만 울린다. */
    data object Backbeat : RhythmFeature

    /** 백비트에 스네어를 더했다. */
    data object BackbeatWithExtra : RhythmFeature

    /** 백비트의 스네어 하나를 옮겼다. */
    data object ShiftedBackbeat : RhythmFeature

    /** 스네어가 셋째 박에만 울린다. */
    data object HalfTime : RhythmFeature
}
