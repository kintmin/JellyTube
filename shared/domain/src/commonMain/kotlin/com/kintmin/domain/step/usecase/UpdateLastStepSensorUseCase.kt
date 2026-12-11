package com.kintmin.domain.step.usecase

import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.extension.toBasicIsoString
import com.kintmin.domain.extension.todayLocalDate
import com.kintmin.domain.step.StepSlot
import com.kintmin.domain.step.repository.StepRepository
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.DebugLog
import kotlinx.coroutines.flow.first
import kotlinx.datetime.TimeZone
import kotlin.time.Clock

class UpdateLastStepSensorUseCase constructor(
    private val stepRepository: StepRepository,
    private val appLog: AppLog,
) {

    suspend operator fun invoke(lastStepSensor: Long): Result<Unit> {
        val today = todayLocalDate().toBasicIsoString()
        val slot = StepSlot.startMillisOf(Clock.System.now().toEpochMilliseconds(), TimeZone.currentSystemDefault())
        // 센서는 걸음마다 오지만 날짜와 칸은 가끔만 바뀐다. 매번 쓰면 걸음당 저장이 세 번이 된다.
        // 저장소를 읽을 수 없으면 건너뛰기를 포기하고 쓴다. 걸음마다 불리는 자리라 예외가 새면
        // 호출자 스코프에 핸들러가 없어 걸음마다 프로세스가 죽는다.
        val storedDate = suspendRunCatching { stepRepository.getLastStepSensorDate().first() }.getOrNull()
        val dateResult = if (storedDate == today) {
            Result.success(Unit)
        } else {
            stepRepository.updateLastStepSensorDate(today)
        }
        val storedSlot = suspendRunCatching { stepRepository.getLastStepSensorSlotMillis().first() }.getOrNull()
        val slotResult = if (storedSlot == slot) {
            Result.success(Unit)
        } else {
            stepRepository.updateLastStepSensorSlotMillis(slot)
        }
        // 칸을 못 썼으면 센서 값도 쓰지 않는다. 칸이 센서 값보다 낡으면 서비스 재시작을 재부팅으로 읽는다.
        val sensorResult = if (slotResult.isSuccess) stepRepository.updateLastStepSensor(lastStepSensor) else slotResult
        return sensorResult
            .mapCatching { dateResult.getOrThrow() }
            // 센서 값이 바뀔 때마다 불려, 실패가 이어지면 걸음마다 Issue 가 쌓인다.
            .onFailure { appLog.sendDebugLog(DebugLog(LogTag.STEP_COUNT, "마지막 걸음 센서 값 저장 실패: ${it.message ?: it::class.simpleName}")) }
    }
}
