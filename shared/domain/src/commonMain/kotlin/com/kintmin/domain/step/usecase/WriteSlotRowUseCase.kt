package com.kintmin.domain.step.usecase

import com.kintmin.domain.step.SlotRowMark
import com.kintmin.domain.step.StepSlot
import com.kintmin.domain.step.model.StepData
import com.kintmin.domain.step.repository.StepRepository
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.DebugLog
import kotlinx.coroutines.sync.withLock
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
    ): Result<Unit> = mark.mutex.withLock {
        val stepData = StepData(rawCreatedTime = millis, stepSensor = stepSensor)
        val previous = mark.liveRowMillis
        val result = if (previous != null && StepSlot.startMillisOf(previous, timeZone) == StepSlot.startMillisOf(millis, timeZone)) {
            stepRepository.replaceStepRow(previous, stepData)
        } else {
            stepRepository.insertStepSensor(stepData)
        }
        result
            .onSuccess { mark.liveRowMillis = millis }
            // 센서 값이 바뀔 때마다 불려 실패가 이어지면 걸음마다 Issue 가 쌓이므로 debug log(breadcrumb) 를 쓴다.
            .onFailure { appLog.sendDebugLog(DebugLog(LogTag.STEP_COUNT, "slot행 저장 실패: ${it.message ?: it::class.simpleName}")) }
    }
}
