package com.kintmin.domain.step.usecase

import com.kintmin.domain.extension.parseBasicIsoDate
import com.kintmin.domain.extension.startOfDayMillis
import com.kintmin.domain.step.StepSlot
import com.kintmin.domain.step.model.LastStepSensor
import com.kintmin.domain.step.repository.StepRepository
import kotlinx.datetime.TimeZone

/**
 * 칸 없이 저장된 기준점(이전 버전)에 오늘 마지막 기록의 칸을 채워 저장한다. 칸이 없으면 읽는 쪽이 그 값이 낡았는지
 * 가릴 수 없어, 재부팅 복원 중에 끊기면 재부팅 전 값이 부팅 뒤 0 뒤에 붙어 통째로 더해진다.
 * 그 기록 뒤의 걸음은 칸 경계 행을 남겼을 것이므로 기준점은 그 칸 안에 있다. 저장하지 못하면 칸 없이 그대로 준다.
 */
class FillLastStepSensorSlotUseCase constructor(
    private val stepRepository: StepRepository,
) {

    suspend operator fun invoke(today: String, saved: LastStepSensor, timeZone: TimeZone): LastStepSensor {
        if (saved.slotStartMillis != null) return saved
        val records = stepRepository.getStepDataListByDate(today).getOrNull() ?: return saved
        val latestMillis = records.maxOfOrNull { it.rawCreatedTime } ?: today.parseBasicIsoDate().startOfDayMillis(timeZone)
        val slot = StepSlot.startMillisOf(latestMillis, timeZone)
        return stepRepository.updateLastStepSensorAtSlot(saved.stepSensor, today, slot, null)
            .map { saved.copy(slotStartMillis = slot, bootId = null) }
            .getOrDefault(saved)
    }
}
