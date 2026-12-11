package com.kintmin.domain.step.usecase

import com.kintmin.domain.step.model.LastStepSensor
import com.kintmin.domain.step.repository.StepRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GetLastStepSensorForTodayUseCaseTest {

    private val stepRepository: StepRepository = mockk()
    private val useCase = GetLastStepSensorForTodayUseCase(stepRepository)

    @Test
    fun `저장소를 읽을 수 없으면 터지지 않고 null 을 준다`() = runTest {
        every { stepRepository.getLastStepSensorForToday(any()) } returns flow { throw IllegalStateException() }

        assertNull(useCase("20261130"))
    }

    @Test
    fun `읽히면 그 값을 칸과 함께 준다`() = runTest {
        every { stepRepository.getLastStepSensorForToday("20261130") } returns flowOf(123L)
        every { stepRepository.getLastStepSensorSlotMillis() } returns flowOf(456L)

        assertEquals(LastStepSensor(stepSensor = 123L, slotStartMillis = 456L), useCase("20261130"))
    }

    @Test
    fun `오늘 값이 없으면 칸이 있어도 null 을 준다`() = runTest {
        every { stepRepository.getLastStepSensorForToday("20261130") } returns flowOf(null)
        every { stepRepository.getLastStepSensorSlotMillis() } returns flowOf(456L)

        assertNull(useCase("20261130"))
    }
}
