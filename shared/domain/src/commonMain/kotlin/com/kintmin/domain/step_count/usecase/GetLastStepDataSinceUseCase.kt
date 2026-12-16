package com.kintmin.domain.step_count.usecase

import com.kintmin.domain.step_count.model.StepData
import com.kintmin.domain.step_count.repository.StepRepository
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.ErrorLog

class GetLastStepDataSinceUseCase constructor(
    private val stepRepository: StepRepository,
    private val appLog: AppLog,
) {

    /** 실패를 "행 없음" 으로 바꾸지 않는다. 행이 있는데 없다고 보면 재부팅으로 오판해 0행을 그 앞에 넣는다. */
    suspend operator fun invoke(startMillis: Long): Result<StepData?> {
        return stepRepository.getLastStepDataSince(startMillis)
            .onFailure { appLog.sendErrorLog(ErrorLog(LogTag.STEP_COUNT, "마지막 걸음 행 읽기 실패", it)) }
    }
}
