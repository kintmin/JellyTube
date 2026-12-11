package com.kintmin.domain.step.usecase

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

class FillLastStepSensorSlotUseCaseTest {

    private val stepRepository: StepRepository = mockk()
    private val useCase = FillLastStepSensorSlotUseCase(stepRepository)
    private val seoul = TimeZone.of("Asia/Seoul")

    private fun millis(hour: Int, minute: Int): Long =
        LocalDateTime(2026, 12, 9, hour, minute).toInstant(seoul).toEpochMilliseconds()

    @Test
    fun `칸이 있으면 그대로 두고 쓰지 않는다`() = runTest {
        val saved = LastStepSensor(74060L, millis(2, 30), "A")

        assertEquals(saved, useCase("20261209", saved, seoul))
        coVerify(exactly = 0) { stepRepository.updateLastStepSensorAtSlot(any(), any(), any(), any()) }
    }

    @Test
    fun `칸이 없으면 오늘 마지막 기록의 칸으로 채워 저장한다`() = runTest {
        coEvery { stepRepository.getStepDataListByDate("20261209") } returns
            Result.success(listOf(StepData(millis(0, 0), 74042L), StepData(millis(2, 0), 74050L)))
        coEvery { stepRepository.updateLastStepSensorAtSlot(any(), any(), any(), any()) } returns Result.success(Unit)

        val filled = useCase("20261209", LastStepSensor(74060L, null, null), seoul)

        assertEquals(LastStepSensor(74060L, millis(2, 0), null), filled)
        coVerify(exactly = 1) { stepRepository.updateLastStepSensorAtSlot(74060L, "20261209", millis(2, 0), null) }
    }

    @Test
    fun `오늘 기록이 없으면 오늘 시작 칸으로 채운다`() = runTest {
        coEvery { stepRepository.getStepDataListByDate("20261209") } returns Result.success(emptyList())
        coEvery { stepRepository.updateLastStepSensorAtSlot(any(), any(), any(), any()) } returns Result.success(Unit)

        assertEquals(millis(0, 0), useCase("20261209", LastStepSensor(100L, null, null), seoul).slotStartMillis)
    }

    @Test
    fun `저장하지 못하면 칸 없이 그대로 준다`() = runTest {
        val saved = LastStepSensor(74060L, null, null)
        coEvery { stepRepository.getStepDataListByDate("20261209") } returns Result.success(listOf(StepData(millis(2, 0), 74050L)))
        coEvery { stepRepository.updateLastStepSensorAtSlot(any(), any(), any(), any()) } returns Result.failure(IllegalStateException())

        assertEquals(saved, useCase("20261209", saved, seoul))
    }
}
