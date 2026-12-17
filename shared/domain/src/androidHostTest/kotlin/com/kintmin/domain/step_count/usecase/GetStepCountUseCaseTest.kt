package com.kintmin.domain.step_count.usecase

import com.kintmin.domain.step_count.repository.StepRepository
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
    fun `기록을 읽을 수 없으면 0이다`() = runTest {
        coEvery { stepRepository.getStepDataListByDate(any()) } returns Result.failure(IllegalStateException())

        assertEquals(0, useCase("20261130"))
    }
}
