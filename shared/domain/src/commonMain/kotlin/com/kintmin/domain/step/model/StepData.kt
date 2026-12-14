package com.kintmin.domain.step.model

/** @param timeZoneId 서비스 시작과 시계·시간대 변경 고정행에만 있다. 그 밖의 행은 직전 고정행의 지역을 따른다. */
data class StepData(
    val rawCreatedTime: Long,
    val stepSensor: Long,
    val timeZoneId: String? = null,
)
