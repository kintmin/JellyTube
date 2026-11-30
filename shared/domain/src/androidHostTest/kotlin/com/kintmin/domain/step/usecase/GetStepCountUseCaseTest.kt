package com.kintmin.domain.step.usecase

import com.kintmin.domain.step.model.StepData
import com.kintmin.domain.step.repository.StepRepository
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class GetStepCountUseCaseTest {

    private val stepRepository: StepRepository = mockk()
    private val useCase = GetStepCountUseCase(
        stepRepository = stepRepository,
        calculateStepCountUseCase = CalculateStepCountUseCase(),
        appLog = mockk(relaxed = true),
    )

    @Test
    fun `설정 저장소를 읽을 수 없어도 DB 기록만으로 센다`() = runTest {
        every { stepRepository.getLastStepSensorForToday(any()) } returns flow { throw IllegalStateException() }
        coEvery { stepRepository.getStepDataListByDate(any()) } returns Result.success(
            listOf(
                StepData(rawCreatedTime = 1L, stepSensor = 100L),
                StepData(rawCreatedTime = 2L, stepSensor = 110L),
            ),
        )

        assertEquals(10, useCase("20261130"))
    }

    @Test
    fun `마지막 센서 값이 있으면 그것까지 이어서 센다`() = runTest {
        every { stepRepository.getLastStepSensorForToday(any()) } returns flowOf(130L)
        coEvery { stepRepository.getStepDataListByDate(any()) } returns Result.success(
            listOf(
                StepData(rawCreatedTime = 1L, stepSensor = 100L),
                StepData(rawCreatedTime = 2L, stepSensor = 110L),
            ),
        )

        assertEquals(30, useCase("20261130"))
    }
}
