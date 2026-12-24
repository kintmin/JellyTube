package com.kintmin.domain.ear_training.model

/** [phrases] 는 앞부분이 같고 끝맺음만 다른 구절이다. 화음마다 울릴 음을 낮은 음부터 담는다. */
data class CadenceQuestion(
    val doMidi: Int,
    val answer: Cadence,
    val phrases: Map<Cadence, List<List<Int>>>,
)
