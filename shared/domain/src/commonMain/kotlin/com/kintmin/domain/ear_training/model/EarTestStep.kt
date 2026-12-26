package com.kintmin.domain.ear_training.model

/** 소리에서 지금 울리는 것. 화면이 알려 주므로 답이 되는 것은 담지 않는다. [order] 는 0부터 센다. */
sealed interface EarTestStep {

    /** 으뜸음을 귀에 세우는 화음. 아직 으뜸음이 아니다. */
    data object TonicChords : EarTestStep

    data object Tonic : EarTestStep

    /** 맞힐 음. */
    data object Asked : EarTestStep

    data class Chord(val order: Int) : EarTestStep

    /** 화음 [chordOrder] 위에 얹힌, 맞힐 멜로디의 음. */
    data class NoteOverChord(val chordOrder: Int) : EarTestStep

    data class Note(val order: Int) : EarTestStep

    data class Melody(val order: Int) : EarTestStep

    /** 되풀이하는 리듬의 바퀴. */
    data class Cycle(val order: Int) : EarTestStep

    /** 폴리리듬 풀이의 [section] 번째 토막에서 막 울린 소리. 그때 울리지 않은 쪽은 null 이다. */
    data class Pulse(val section: Int, val upperOrder: Int?, val lowerOrder: Int?) : EarTestStep
}

/** [startTick] 부터 울리는 것. 쉬는 동안이면 [step] 이 null 이다. */
data class TimedStep(val startTick: Int, val step: EarTestStep?)
