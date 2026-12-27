package com.kintmin.domain.ear_training.model

/** 박자를 묻는다. [phrases] 는 같은 화음을 박자마다 친 것이고, [hasDrums] 가 아니면 문제에서 드럼을 뺀다. */
data class MeterQuestion(
    val answer: Meter,
    val bpm: Int,
    val hasDrums: Boolean,
    val phrases: Map<Meter, List<Bar>>,
) {
    /** 한 마디. [chord] 는 낮은 음부터 담는다. [melody] 와 [kicks], [snares] 의 자리는 마디 안에서 센 8분음표다. */
    data class Bar(
        val bassMidi: Int,
        val chord: List<Int>,
        val melody: Map<Int, Int>,
        val kicks: List<Int>,
        val snares: List<Int>,
    )
}
