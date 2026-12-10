package com.kintmin.domain.listening_mode.usecase

import com.kintmin.domain.app_setting.repository.AppSettingRepository
import com.kintmin.domain.device.repository.DeviceStatusRepository
import com.kintmin.domain.listening_mode.model.ListeningModeSession
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.DebugLog
import com.kintmin.log.model.ErrorLog

/**
 * 시스템이 프로세스를 끝내거나 기기가 꺼지면 앱 안에서는 아무것도 남길 수 없다. 그래서 보이는 동안
 * 표식을 남겨 두고 다음 실행이 [ReportAbnormalListeningModeExitUseCase] 로 알아챈다.
 */
class StartListeningModeSessionUseCase constructor(
    private val deviceStatusRepository: DeviceStatusRepository,
    private val appSettingRepository: AppSettingRepository,
    private val appLog: AppLog,
) {
    suspend operator fun invoke(nowMillis: Long) {
        // 외부 화면에 미러링 중이면 시스템이 매 프레임 그 화면에도 합성해 GPU 부담이 커진다.
        val displays = deviceStatusRepository.getExternalDisplays()
            .onFailure { appLog.sendErrorLog(ErrorLog(LogTag.LISTENING_MODE, "외부 화면을 읽지 못함", it)) }
            .getOrNull()
        val described = when {
            displays == null -> "알 수 없음"
            displays.isEmpty() -> "없음"
            else -> displays.joinToString { "${it.name ?: "이름 없음"} ${it.width}x${it.height}" }
        }
        appLog.sendDebugLog(DebugLog(LogTag.LISTENING_MODE, "보임: 외부 화면=$described"))

        val bootId = deviceStatusRepository.getBootId()
            .onFailure { appLog.sendErrorLog(ErrorLog(LogTag.LISTENING_MODE, "부팅 식별자를 읽지 못함", it)) }
            .getOrNull()
        appSettingRepository.startListeningModeSession(ListeningModeSession(bootId, nowMillis))
            .onFailure { appLog.sendErrorLog(ErrorLog(LogTag.LISTENING_MODE, "감상모드 표식을 남기지 못함", it)) }
    }
}
