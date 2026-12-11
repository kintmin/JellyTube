package com.kintmin.domain.step.usecase

import com.kintmin.domain.step.model.LastStepSensor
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
        every { stepRepository.getLastStepSensorForToday(any()) } returns flowOf(LastStepSensor(130L, null, null))
        coEvery { stepRepository.getStepDataListByDate(any()) } returns Result.success(
            listOf(
                StepData(rawCreatedTime = 1L, stepSensor = 100L),
                StepData(rawCreatedTime = 2L, stepSensor = 110L),
            ),
        )

        assertEquals(30, useCase("20261130"))
    }

    @Test
    fun `마지막 센서 값보다 늦은 칸의 기록이 있으면 마지막 센서 값을 이어 붙이지 않는다`() = runTest {
        // 재부팅 복원 행과 부팅 시각 0 이 쓰이고 마지막 센서 값은 아직 재부팅 전 값이다.
        every { stepRepository.getLastStepSensorForToday(any()) } returns flowOf(LastStepSensor(74060L, 0L, "A"))
        coEvery { stepRepository.getStepDataListByDate(any()) } returns Result.success(
            listOf(
                StepData(rawCreatedTime = 0L, stepSensor = 74050L),
                StepData(rawCreatedTime = 1_800_000L, stepSensor = 74060L),
                StepData(rawCreatedTime = 3_600_000L, stepSensor = 0L),
            ),
        )

        assertEquals(10, useCase("20261130"))
    }
}
