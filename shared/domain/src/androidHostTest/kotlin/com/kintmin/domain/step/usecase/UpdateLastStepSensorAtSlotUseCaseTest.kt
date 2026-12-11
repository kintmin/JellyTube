package com.kintmin.domain.step.usecase

import com.kintmin.domain.step.repository.StepRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateLastStepSensorAtSlotUseCaseTest {

    private val stepRepository: StepRepository = mockk()
    private val useCase = UpdateLastStepSensorAtSlotUseCase(stepRepository, mockk(relaxed = true))
    private val seoul = TimeZone.of("Asia/Seoul")

    @Test
    fun `날짜는 칸의 그 지역 날짜로 함께 쓴다`() = runTest {
        val slot = LocalDateTime(2026, 12, 9, 23, 30).toInstant(seoul).toEpochMilliseconds()
        coEvery { stepRepository.updateLastStepSensorAtSlot(any(), any(), any(), any()) } returns Result.success(Unit)

        assertTrue(useCase(74060L, slot, "A", seoul).isSuccess)

        coVerify(exactly = 1) { stepRepository.updateLastStepSensorAtSlot(74060L, "20261209", slot, "A") }
    }

    @Test
    fun `부팅 식별자를 모르면 null 로 넘긴다`() = runTest {
        val slot = LocalDateTime(2026, 12, 9, 2, 30).toInstant(seoul).toEpochMilliseconds()
        coEvery { stepRepository.updateLastStepSensorAtSlot(any(), any(), any(), any()) } returns Result.success(Unit)

        useCase(74060L, slot, null, seoul)

        coVerify(exactly = 1) { stepRepository.updateLastStepSensorAtSlot(74060L, "20261209", slot, null) }
    }

    @Test
    fun `저장이 실패하면 실패로 돌려준다`() = runTest {
        coEvery { stepRepository.updateLastStepSensorAtSlot(any(), any(), any(), any()) } returns Result.failure(IllegalStateException())

        assertTrue(useCase(74060L, 0L, "A", seoul).isFailure)
    }
}
