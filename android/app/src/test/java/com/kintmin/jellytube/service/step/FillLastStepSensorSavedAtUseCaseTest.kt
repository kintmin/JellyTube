package com.kintmin.jellytube.service.step

import com.kintmin.domain.step.model.LastStepSensor
import com.kintmin.domain.step.model.StepData
import com.kintmin.domain.step.repository.StepRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.junit.Assert.assertEquals
import org.junit.Test

class FillLastStepSensorSavedAtUseCaseTest {

    private val stepRepository: StepRepository = mockk {
        coEvery { updateLastStepSensorAt(any(), any(), any(), any()) } returns Result.success(Unit)
    }
    private val useCase = FillLastStepSensorSavedAtUseCase(stepRepository)
    private val seoul = TimeZone.of("Asia/Seoul")
    private val dayStart = millis(0, 0)

    private fun millis(hour: Int, minute: Int): Long =
        LocalDateTime(2026, 12, 9, hour, minute).toInstant(seoul).toEpochMilliseconds()

    private fun records(vararg rows: StepData) {
        coEvery { stepRepository.getStepDataListByDate("20261209") } returns Result.success(rows.toList())
    }

    @Test
    fun `시각이 있으면 그대로 두고 쓰지 않는다`() = runTest {
        val saved = LastStepSensor(74060L, millis(2, 35), "A")

        assertEquals(saved, useCase("20261209", dayStart, saved, bootMillis = millis(5, 53)))
        coVerify(exactly = 0) { stepRepository.updateLastStepSensorAt(any(), any(), any(), any()) }
    }

    @Test
    fun `부팅 뒤 기록이 없으면 부팅 직전으로 채워 저장한다`() = runTest {
        records(StepData(millis(0, 0), 74042L), StepData(millis(2, 0), 74050L))

        val filled = useCase("20261209", dayStart, LastStepSensor(74060L, null, null), bootMillis = millis(5, 53))

        assertEquals(LastStepSensor(74060L, millis(5, 53) - 1, null), filled)
        coVerify(exactly = 1) { stepRepository.updateLastStepSensorAt(74060L, "20261209", millis(5, 53) - 1, null) }
    }

    @Test
    fun `부팅 뒤 기록이 있으면 마지막 기록 시각으로 채운다`() = runTest {
        records(StepData(millis(0, 0), 1000L), StepData(millis(9, 12), 1100L))

        val filled = useCase("20261209", dayStart, LastStepSensor(1120L, null, null), bootMillis = millis(5, 53))

        assertEquals(millis(9, 12), filled.savedAtMillis)
    }

    @Test
    fun `저장하지 못하면 시각 없이 그대로 준다`() = runTest {
        val saved = LastStepSensor(74060L, null, null)
        records(StepData(millis(2, 0), 74050L))
        coEvery { stepRepository.updateLastStepSensorAt(any(), any(), any(), any()) } returns Result.failure(IllegalStateException())

        assertEquals(saved, useCase("20261209", dayStart, saved, bootMillis = millis(5, 53)))
    }
}
