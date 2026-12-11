package com.kintmin.domain.listening_mode.usecase

import com.kintmin.domain.listening_mode.repository.ListeningModeSessionRepository
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.DebugLog
import com.kintmin.log.model.ErrorLog

/** 백그라운드로 간 뒤 시스템이 프로세스를 끝내는 것은 정상이라, 나갈 때만이 아니라 가려질 때도 지운다. */
class EndListeningModeSessionUseCase constructor(
    private val listeningModeSessionRepository: ListeningModeSessionRepository,
    private val appLog: AppLog,
) {
    suspend operator fun invoke() {
        appLog.sendDebugLog(DebugLog(LogTag.LISTENING_MODE, "가려짐"))
        listeningModeSessionRepository.clearSession()
            .onFailure { appLog.sendErrorLog(ErrorLog(LogTag.LISTENING_MODE, "감상모드 표식을 지우지 못함", it)) }
    }
}
