package com.kintmin.domain.listening_mode.usecase

import com.kintmin.domain.device.repository.DeviceStatusRepository
import com.kintmin.domain.listening_mode.repository.ListeningModeSessionRepository
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.ErrorLog

/** 앱이 시작할 때 한 번 부른다. 감상모드가 보이던 중에 프로세스가 끝났으면 실패로 올린다. */
class ReportAbnormalListeningModeExitUseCase constructor(
    private val deviceStatusRepository: DeviceStatusRepository,
    private val listeningModeSessionRepository: ListeningModeSessionRepository,
    private val appLog: AppLog,
) {
    /** [launchedAtMillis] 뒤에 남은 표식은 복원된 감상모드가 이번 실행에서 남긴 것이다. */
    suspend operator fun invoke(launchedAtMillis: Long) {
        val session = listeningModeSessionRepository.getSession()
            .onFailure { appLog.sendErrorLog(ErrorLog(LogTag.LISTENING_MODE, "감상모드 표식을 읽지 못함", it)) }
            .getOrNull() ?: return
        if (session.startedAtMillis >= launchedAtMillis) return
        val bootId = deviceStatusRepository.getBootId().getOrNull()
        val rebooted = if (session.bootId == null || bootId == null) "unknown" else (session.bootId != bootId).toString()
        appLog.sendErrorLog(
            ErrorLog(
                tag = LogTag.LISTENING_MODE,
                message = "감상모드 중 비정상 종료",
                extras = mapOf("rebooted" to rebooted, "startedAtMillis" to session.startedAtMillis.toString()),
            ),
        )
        // 복원된 감상모드가 그 사이에 새 표식을 남겼을 수 있다.
        listeningModeSessionRepository.clearSessionIfUnchanged(session)
            .onFailure { appLog.sendErrorLog(ErrorLog(LogTag.LISTENING_MODE, "감상모드 표식을 지우지 못함", it)) }
    }
}
