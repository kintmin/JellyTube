package com.kintmin.domain.step_count.usecase

import com.kintmin.domain.step_count.model.StepData
import com.kintmin.domain.step_count.repository.StepRepository
import com.kintmin.domain.step_count.rule.SlotRowMark
import com.kintmin.domain.step_count.rule.StepSlot
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.DebugLog
import kotlinx.datetime.TimeZone

class WriteSlotRowUseCase constructor(
    private val stepRepository: StepRepository,
    private val appLog: AppLog,
) {

    suspend operator fun invoke(
        mark: SlotRowMark,
        millis: Long,
        stepSensor: Long,
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
    ): Result<Unit> = mark.write(millis) { previous ->
        val stepData = StepData(rawCreatedTime = millis, stepSensor = stepSensor)
        if (previous != null && StepSlot.startMillisOf(previous, timeZone) == StepSlot.startMillisOf(millis, timeZone)) {
            stepRepository.replaceStepRow(previous, stepData)
        } else {
            stepRepository.insertStepSensor(stepData)
        }
    }
        // 센서 값이 바뀔 때마다 불려 실패가 이어지면 걸음마다 Issue 가 쌓이므로 debug log(breadcrumb) 를 쓴다.
        .onFailure { appLog.sendDebugLog(DebugLog(LogTag.STEP_COUNT, "slot행 저장 실패: ${it.message ?: it::class.simpleName}")) }
}
