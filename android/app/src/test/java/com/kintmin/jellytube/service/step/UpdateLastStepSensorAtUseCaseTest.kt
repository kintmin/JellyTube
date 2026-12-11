package com.kintmin.jellytube.service.step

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

class UpdateLastStepSensorAtUseCaseTest {

    private val stepRepository: StepRepository = mockk()
    private val useCase = UpdateLastStepSensorAtUseCase(stepRepository, mockk(relaxed = true))
    private val seoul = TimeZone.of("Asia/Seoul")

    @Test
    fun `날짜는 읽은 시각의 그 지역 날짜로 함께 쓴다`() = runTest {
        val savedAt = LocalDateTime(2026, 12, 9, 23, 59).toInstant(seoul).toEpochMilliseconds()
        coEvery { stepRepository.updateLastStepSensorAt(any(), any(), any(), any()) } returns Result.success(Unit)

        assertTrue(useCase(74060L, savedAt, "A", seoul).isSuccess)

        coVerify(exactly = 1) { stepRepository.updateLastStepSensorAt(74060L, "20261209", savedAt, "A") }
    }

    @Test
    fun `저장이 실패하면 실패로 돌려준다`() = runTest {
        coEvery { stepRepository.updateLastStepSensorAt(any(), any(), any(), any()) } returns Result.failure(IllegalStateException())

        assertTrue(useCase(74060L, 0L, "A", seoul).isFailure)
    }
}
