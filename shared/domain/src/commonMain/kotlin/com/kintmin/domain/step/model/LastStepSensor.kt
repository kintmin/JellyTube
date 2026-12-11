package com.kintmin.domain.step.model

/** [slotStartMillis] 는 이 값을 쓴 때가 든 칸의 시작이다. 칸을 적기 전 버전이 쓴 값이면 null 이다. */
data class LastStepSensor(
    val stepSensor: Long,
    val slotStartMillis: Long?,
)
