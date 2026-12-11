package com.kintmin.jellytube.service.step

import com.kintmin.domain.step.repository.StepRepository
import com.kintmin.log.AppLog
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClearStepDataFromOtherDeviceUseCaseTest {

    private val stepRepository: StepRepository = mockk {
        coEvery { updateStepDeviceId(any()) } returns Result.success(Unit)
        coEvery { clearStepDataForDevice(any()) } returns Result.success(Unit)
    }
    private val useCase = ClearStepDataFromOtherDeviceUseCase(stepRepository, mockk<AppLog>(relaxed = true))

    @Test
    fun `같은 기기면 아무것도 지우지 않는다`() = runTest {
        every { stepRepository.getStepDeviceId() } returns flowOf("this")

        assertTrue(useCase("this"))
        coVerify(exactly = 0) { stepRepository.clearStepDataForDevice(any()) }
        coVerify(exactly = 0) { stepRepository.updateStepDeviceId(any()) }
    }

    @Test
    fun `식별자가 없으면 지우지 않고 이 기기 것으로 남긴다`() = runTest {
        every { stepRepository.getStepDeviceId() } returns flowOf(null)

        assertTrue(useCase("this"))
        coVerify(exactly = 0) { stepRepository.clearStepDataForDevice(any()) }
        coVerify(exactly = 1) { stepRepository.updateStepDeviceId("this") }
    }

    @Test
    fun `다른 기기에서 쌓인 데이터면 지운다`() = runTest {
        every { stepRepository.getStepDeviceId() } returns flowOf("other")

        assertTrue(useCase("this"))
        coVerify(exactly = 1) { stepRepository.clearStepDataForDevice("this") }
    }

    @Test
    fun `지우지 못하면 실패로 알린다`() = runTest {
        every { stepRepository.getStepDeviceId() } returns flowOf("other")
        coEvery { stepRepository.clearStepDataForDevice(any()) } returns Result.failure(IllegalStateException())

        assertFalse(useCase("this"))
    }

    @Test
    fun `식별자를 읽지 못하면 지우지도 남기지도 않고 실패로 알린다`() = runTest {
        every { stepRepository.getStepDeviceId() } returns flow { throw IllegalStateException() }

        assertFalse(useCase("this"))
        coVerify(exactly = 0) { stepRepository.clearStepDataForDevice(any()) }
        coVerify(exactly = 0) { stepRepository.updateStepDeviceId(any()) }
    }
}
