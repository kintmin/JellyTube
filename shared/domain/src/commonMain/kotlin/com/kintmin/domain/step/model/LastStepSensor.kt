package com.kintmin.domain.step.model

import com.kintmin.domain.step.StepSlot
import kotlinx.datetime.TimeZone

/**
 * [slotStartMillis]·[bootId] 는 이 값을 쓴 칸의 시작과 그때의 부팅 식별자다. 누적 센서는 부팅이 바뀌면 0 부터 다시 센다.
 * 칸을 적지 않는 쪽(iOS, 이전 버전)이 쓴 값이거나 식별자를 읽지 못했으면 null 이다.
 */
data class LastStepSensor(
    val stepSensor: Long,
    val slotStartMillis: Long?,
    val bootId: String?,
) {

    /**
     * 이 값보다 늦은 칸의 기록이 있으면 이 값은 낡았다. 그 기록이 쓰이고 이 값이 아직 쓰이지 않은 채
     * 멈춘 것이고, 그 기록은 이 값 이후의 걸음을 이미 담고 있다. 이어 붙이면 재부팅 전 값이 부팅 뒤 0 뒤에 와 통째로 더해진다.
     */
    fun isBehind(records: List<StepData>, timeZone: TimeZone): Boolean {
        val slot = slotStartMillis ?: return false
        return records.any { StepSlot.startMillisOf(it.rawCreatedTime, timeZone) > slot }
    }
}
