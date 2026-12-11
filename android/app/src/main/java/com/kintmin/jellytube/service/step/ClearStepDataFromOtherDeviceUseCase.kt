package com.kintmin.jellytube.service.step

import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.step.repository.StepRepository
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.ErrorLog
import kotlinx.coroutines.flow.first

/**
 * OS 기기 간 이전은 DB 와 설정을 파일째 옮겨 다른 기기의 걸음 기록과 센서 값이 따라온다. 센서 값은 기기마다 따로 세므로
 * 이 기기의 값과 이어지면 걸음이 부풀거나 사라진다. 그래서 다른 기기에서 쌓인 걸음 데이터는 지운다.
 * 식별자를 남기기 전 버전에서 넘어온 데이터는 가릴 수 없어 이 기기 것으로 받아들인다.
 */
class ClearStepDataFromOtherDeviceUseCase constructor(
    private val stepRepository: StepRepository,
    private val appLog: AppLog,
) {

    /** 끝나지 못하면 false 다. 그때 걸음을 쓰면 다른 기기의 기록 위에 쌓인다. */
    suspend operator fun invoke(deviceId: String): Boolean {
        val stored = suspendRunCatching { stepRepository.getStepDeviceId().first() }
            .getOrElse { return fail("걸음 기기 식별자 읽기 실패", it) }
        val result = when (stored) {
            deviceId -> return true
            null -> stepRepository.updateStepDeviceId(deviceId)
            else -> stepRepository.clearStepDataForDevice(deviceId)
        }
        return result.fold({ true }, { fail("다른 기기 걸음 데이터 정리 실패", it) })
    }

    private fun fail(message: String, throwable: Throwable): Boolean {
        appLog.sendErrorLog(ErrorLog(LogTag.STEP_COUNT, message, throwable))
        return false
    }
}
