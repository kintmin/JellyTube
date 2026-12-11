package com.kintmin.jellytube.service.step

import com.kintmin.domain.step.model.LastStepSensor
import com.kintmin.domain.step.repository.StepRepository

/**
 * 시각 없이 저장된 기준점(이전 버전)에 시각을 채워 저장한다. 시각이 없으면 읽는 쪽이 그 값이 낡았는지 가릴 수 없어,
 * 재부팅 복원 중에 끊기면 재부팅 전 값이 부팅 뒤 0 뒤에 붙어 통째로 더해진다.
 * 이전 버전도 켜질 때마다 행을 남겼으므로 부팅 뒤 행이 없으면 기준점은 부팅 전 것이고 부팅 직전으로 둔다. 있으면 마지막 행 시각이다
 * — 그보다 앞서면 읽는 쪽이 기준점을 낡았다고 버린다. 저장하지 못하면 시각 없이 그대로 준다.
 */
class FillLastStepSensorSavedAtUseCase(
    private val stepRepository: StepRepository,
) {

    suspend operator fun invoke(today: String, todayStartMillis: Long, saved: LastStepSensor, bootMillis: Long): LastStepSensor {
        if (saved.savedAtMillis != null) return saved
        val records = stepRepository.getStepDataListByDate(today).getOrNull() ?: return saved
        val latestMillis = records.maxOfOrNull { it.rawCreatedTime } ?: todayStartMillis
        val savedAt = if (bootMillis > latestMillis) bootMillis - 1 else latestMillis
        return stepRepository.updateLastStepSensorAt(saved.stepSensor, today, savedAt, null)
            .map { saved.copy(savedAtMillis = savedAt, bootId = null) }
            .getOrDefault(saved)
    }
}
