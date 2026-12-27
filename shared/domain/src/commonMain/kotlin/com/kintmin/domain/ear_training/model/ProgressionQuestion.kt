package com.kintmin.domain.ear_training.model

/** [voicings] 는 [answer] 의 화음마다 울리는 음을 낮은 음부터 담는다. */
data class ProgressionQuestion(
    val tonality: Tonality,
    val tonicMidi: Int,
    val answer: List<ProgressionChord>,
    val voicings: List<List<Int>>,
)
