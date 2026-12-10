package com.kintmin.domain.listening_mode

import com.kintmin.domain.device.model.ExternalDisplay
import com.kintmin.domain.device.repository.DeviceStatusRepository
import com.kintmin.domain.listening_mode.model.ListeningModeSession
import com.kintmin.domain.listening_mode.repository.ListeningModeSessionRepository
import com.kintmin.domain.listening_mode.usecase.EndListeningModeSessionUseCase
import com.kintmin.domain.listening_mode.usecase.ReportAbnormalListeningModeExitUseCase
import com.kintmin.domain.listening_mode.usecase.StartListeningModeSessionUseCase
import com.kintmin.log.AppLog
import com.kintmin.log.model.DebugLog
import com.kintmin.log.model.ErrorLog
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.Test

class ListeningModeSessionUseCaseTest {

    private val deviceStatusRepository = mockk<DeviceStatusRepository> {
        every { getBootId() } returns Result.success("12")
        every { getExternalDisplays() } returns Result.success(emptyList())
    }
    private val sessionRepository = mockk<ListeningModeSessionRepository> {
        coEvery { startSession(any()) } returns Result.success(Unit)
        coEvery { clearSession() } returns Result.success(Unit)
        coEvery { clearSessionIfUnchanged(any()) } returns Result.success(Unit)
    }
    private val appLog = mockk<AppLog>(relaxed = true)

    private val start = StartListeningModeSessionUseCase(deviceStatusRepository, sessionRepository, appLog)
    private val end = EndListeningModeSessionUseCase(sessionRepository, appLog)
    private val report = ReportAbnormalListeningModeExitUseCase(deviceStatusRepository, sessionRepository, appLog)

    @Test
    fun `보이면 부팅 식별자와 시각을 표식으로 남기고 외부 화면을 로그에 남긴다`() = runTest {
        every { deviceStatusRepository.getExternalDisplays() } returns
            Result.success(listOf(ExternalDisplay(name = "HDMI 화면", width = 1280, height = 720)))

        start(nowMillis = 1_000L)

        coVerify { sessionRepository.startSession(ListeningModeSession(bootId = "12", startedAtMillis = 1_000L)) }
        verify { appLog.sendDebugLog(match<DebugLog> { it.message == "보임: 외부 화면=HDMI 화면 1280x720" }) }
    }

    @Test
    fun `부팅 식별자를 읽지 못해도 표식은 남긴다`() = runTest {
        every { deviceStatusRepository.getBootId() } returns Result.failure(IllegalStateException())

        start(nowMillis = 1_000L)

        coVerify { sessionRepository.startSession(ListeningModeSession(bootId = null, startedAtMillis = 1_000L)) }
    }

    @Test
    fun `가려지면 표식을 지운다`() = runTest {
        end()

        coVerify { sessionRepository.clearSession() }
    }

    @Test
    fun `표식이 없으면 아무것도 올리지 않는다`() = runTest {
        coEvery { sessionRepository.getSession() } returns Result.success(null)

        report(launchedAtMillis = 10_000L)

        verify(exactly = 0) { appLog.sendErrorLog(any()) }
        coVerify(exactly = 0) { sessionRepository.clearSessionIfUnchanged(any()) }
    }

    @Test
    fun `이번 실행이 시작된 뒤에 남은 표식은 올리지도 지우지도 않는다`() = runTest {
        coEvery { sessionRepository.getSession() } returns
            Result.success(ListeningModeSession(bootId = "12", startedAtMillis = 10_000L))

        report(launchedAtMillis = 10_000L)

        verify(exactly = 0) { appLog.sendErrorLog(any()) }
        coVerify(exactly = 0) { sessionRepository.clearSessionIfUnchanged(any()) }
    }

    @Test
    fun `같은 부팅에서 표식이 남아 있으면 앱만 죽은 것으로 올리고 지운다`() = runTest {
        coEvery { sessionRepository.getSession() } returns
            Result.success(ListeningModeSession(bootId = "12", startedAtMillis = 1_000L))

        report(launchedAtMillis = 10_000L)

        verify { appLog.sendErrorLog(match<ErrorLog> { it.message == "감상모드 중 비정상 종료" && it.extras["rebooted"] == "false" }) }
        coVerify { sessionRepository.clearSessionIfUnchanged(ListeningModeSession(bootId = "12", startedAtMillis = 1_000L)) }
    }

    @Test
    fun `부팅 식별자가 바뀌었으면 기기가 다시 켜진 것으로 올린다`() = runTest {
        coEvery { sessionRepository.getSession() } returns
            Result.success(ListeningModeSession(bootId = "11", startedAtMillis = 1_000L))

        report(launchedAtMillis = 10_000L)

        verify { appLog.sendErrorLog(match<ErrorLog> { it.extras["rebooted"] == "true" }) }
    }

    @Test
    fun `부팅 식별자를 모르면 다시 켜졌는지 모른다고 올린다`() = runTest {
        coEvery { sessionRepository.getSession() } returns
            Result.success(ListeningModeSession(bootId = null, startedAtMillis = 1_000L))

        report(launchedAtMillis = 10_000L)

        verify { appLog.sendErrorLog(match<ErrorLog> { it.extras["rebooted"] == "unknown" }) }
    }
}
