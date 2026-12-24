package com.kintmin.domain.ear_training.model

/** 짧은 멜로디. [steps] 는 도에서 음계를 따라 센 칸 수, [lengths] 는 반 박을 1 로 센 길이다. */
data class Motif(val steps: List<Int>, val lengths: List<Int>) {

    val starts: List<Int> get() = lengths.runningFold(0, Int::plus).dropLast(1)

    val totalLength: Int get() = lengths.sum()
}
