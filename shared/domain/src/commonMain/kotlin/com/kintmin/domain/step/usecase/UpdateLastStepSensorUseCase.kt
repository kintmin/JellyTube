package com.kintmin.domain.step.usecase

import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.extension.toBasicIsoString
import com.kintmin.domain.extension.todayLocalDate
import com.kintmin.domain.step.repository.StepRepository
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.DebugLog
import kotlinx.coroutines.flow.first
import kotlin.time.Clock

class UpdateLastStepSensorUseCase constructor(
    private val stepRepository: StepRepository,
    private val appLog: AppLog,
) {

    suspend operator fun invoke(lastStepSensor: Long): Result<Unit> {
        val today = todayLocalDate().toBasicIsoString()
        // 센서는 걸음마다 오지만 날짜는 하루에 한 번만 바뀐다. 매번 쓰면 걸음당 저장이 두 번이 된다.
        // 저장소를 읽을 수 없으면 건너뛰기를 포기하고 쓴다. 걸음마다 불리는 자리라 예외가 새면
        // 호출자 스코프에 핸들러가 없어 걸음마다 프로세스가 죽는다.
        val storedDate = suspendRunCatching { stepRepository.getLastStepSensorDate().first() }.getOrNull()
        val dateResult = if (storedDate == today) {
            Result.success(Unit)
        } else {
            stepRepository.updateLastStepSensorDate(today)
        }
        return stepRepository.updateLastStepSensor(lastStepSensor, Clock.System.now().toEpochMilliseconds())
            .mapCatching { dateResult.getOrThrow() }
            // 센서 값이 바뀔 때마다 불려, 실패가 이어지면 걸음마다 Issue 가 쌓인다.
            .onFailure { appLog.sendDebugLog(DebugLog(LogTag.STEP_COUNT, "마지막 걸음 센서 값 저장 실패: ${it.message ?: it::class.simpleName}")) }
    }
}
