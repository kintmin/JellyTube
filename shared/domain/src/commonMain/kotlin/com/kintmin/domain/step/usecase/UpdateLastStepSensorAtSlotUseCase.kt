package com.kintmin.domain.step.usecase

import com.kintmin.domain.extension.toBasicIsoString
import com.kintmin.domain.step.repository.StepRepository
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.DebugLog
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** Android 재부팅 보정용. 날짜는 [slotStartMillis] 의 날짜다 — 칸과 날짜가 서로 다른 순간을 가리키지 않게 한다. */
class UpdateLastStepSensorAtSlotUseCase constructor(
    private val stepRepository: StepRepository,
    private val appLog: AppLog,
) {

    suspend operator fun invoke(stepSensor: Long, slotStartMillis: Long, bootCount: Int?, timeZone: TimeZone): Result<Unit> {
        val date = Instant.fromEpochMilliseconds(slotStartMillis).toLocalDateTime(timeZone).date.toBasicIsoString()
        return stepRepository.updateLastStepSensorAtSlot(stepSensor, date, slotStartMillis, bootCount)
            // 센서 값이 바뀔 때마다 불려, 실패가 이어지면 걸음마다 Issue 가 쌓인다.
            .onFailure { appLog.sendDebugLog(DebugLog(LogTag.STEP_COUNT, "마지막 걸음 센서 값 저장 실패: ${it.message ?: it::class.simpleName}")) }
    }
}
