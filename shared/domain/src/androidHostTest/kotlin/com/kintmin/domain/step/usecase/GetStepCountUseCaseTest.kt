package com.kintmin.domain.step.usecase

import com.kintmin.domain.step.model.StepData
import com.kintmin.domain.step.repository.StepRepository
import io.mockk.coEvery
import io.mockk.mockk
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
    fun `그날의 행만으로 센다`() = runTest {
        coEvery { stepRepository.getStepDataListByDate(any()) } returns Result.success(
            listOf(
                StepData(rawCreatedTime = 1L, stepSensor = 100L),
                StepData(rawCreatedTime = 2L, stepSensor = 110L),
                StepData(rawCreatedTime = 3L, stepSensor = 130L),
            ),
        )

        assertEquals(30, useCase("20261130"))
    }

    @Test
    fun `기록을 읽을 수 없으면 0이다`() = runTest {
        coEvery { stepRepository.getStepDataListByDate(any()) } returns Result.failure(IllegalStateException())

        assertEquals(0, useCase("20261130"))
    }
}
