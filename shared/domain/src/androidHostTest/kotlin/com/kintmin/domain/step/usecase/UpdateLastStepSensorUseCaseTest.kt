package com.kintmin.domain.step.usecase

import com.kintmin.domain.extension.toBasicIsoString
import com.kintmin.domain.extension.todayLocalDate
import com.kintmin.domain.step.StepSlot
import com.kintmin.domain.step.repository.StepRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.time.Clock

class UpdateLastStepSensorUseCaseTest {

    private val stepRepository: StepRepository = mockk()
    private val useCase = UpdateLastStepSensorUseCase(stepRepository, mockk(relaxed = true))

    private val today = todayLocalDate().toBasicIsoString()
    private val slot = StepSlot.startMillisOf(Clock.System.now().toEpochMilliseconds(), TimeZone.currentSystemDefault())

    @Before
    fun setUp() {
        every { stepRepository.getLastStepSensorSlotMillis() } returns flowOf(slot)
    }

    @Test
    fun `저장된 날짜가 오늘이면 날짜를 다시 쓰지 않는다`() = runTest {
        every { stepRepository.getLastStepSensorDate() } returns flowOf(today)
        coEvery { stepRepository.updateLastStepSensor(any()) } returns Result.success(Unit)

        assertTrue(useCase(100L).isSuccess)

        coVerify(exactly = 0) { stepRepository.updateLastStepSensorDate(any()) }
        coVerify(exactly = 1) { stepRepository.updateLastStepSensor(100L) }
    }

    @Test
    fun `저장된 날짜가 지난 날이면 오늘로 쓴다`() = runTest {
        every { stepRepository.getLastStepSensorDate() } returns flowOf("20200101")
        coEvery { stepRepository.updateLastStepSensorDate(any()) } returns Result.success(Unit)
        coEvery { stepRepository.updateLastStepSensor(any()) } returns Result.success(Unit)

        assertTrue(useCase(100L).isSuccess)

        coVerify(exactly = 1) { stepRepository.updateLastStepSensorDate(today) }
    }

    @Test
    fun `저장된 날짜가 없으면 오늘로 쓴다`() = runTest {
        every { stepRepository.getLastStepSensorDate() } returns flowOf(null)
        coEvery { stepRepository.updateLastStepSensorDate(any()) } returns Result.success(Unit)
        coEvery { stepRepository.updateLastStepSensor(any()) } returns Result.success(Unit)

        assertTrue(useCase(100L).isSuccess)

        coVerify(exactly = 1) { stepRepository.updateLastStepSensorDate(today) }
    }

    @Test
    fun `저장된 날짜를 읽을 수 없으면 터지지 않고 오늘로 쓴다`() = runTest {
        every { stepRepository.getLastStepSensorDate() } returns flow { throw IllegalStateException() }
        coEvery { stepRepository.updateLastStepSensorDate(any()) } returns Result.success(Unit)
        coEvery { stepRepository.updateLastStepSensor(any()) } returns Result.success(Unit)

        assertTrue(useCase(100L).isSuccess)

        coVerify(exactly = 1) { stepRepository.updateLastStepSensorDate(today) }
    }

    @Test
    fun `날짜 저장이 실패하면 실패로 돌려준다`() = runTest {
        every { stepRepository.getLastStepSensorDate() } returns flowOf("20200101")
        coEvery { stepRepository.updateLastStepSensorDate(any()) } returns Result.failure(IllegalStateException())
        coEvery { stepRepository.updateLastStepSensor(any()) } returns Result.success(Unit)

        assertTrue(useCase(100L).isFailure)
    }

    @Test
    fun `센서 저장이 실패하면 실패로 돌려준다`() = runTest {
        every { stepRepository.getLastStepSensorDate() } returns flowOf(today)
        coEvery { stepRepository.updateLastStepSensor(any()) } returns Result.failure(IllegalStateException())

        assertTrue(useCase(100L).isFailure)
    }

    @Test
    fun `저장된 칸이 지금 칸이면 칸을 다시 쓰지 않는다`() = runTest {
        every { stepRepository.getLastStepSensorDate() } returns flowOf(today)
        coEvery { stepRepository.updateLastStepSensor(any()) } returns Result.success(Unit)

        assertTrue(useCase(100L).isSuccess)

        coVerify(exactly = 0) { stepRepository.updateLastStepSensorSlotMillis(any()) }
    }

    @Test
    fun `저장된 칸이 지난 칸이면 지금 칸으로 쓴다`() = runTest {
        every { stepRepository.getLastStepSensorDate() } returns flowOf(today)
        every { stepRepository.getLastStepSensorSlotMillis() } returns flowOf(slot - StepSlot.MILLIS)
        coEvery { stepRepository.updateLastStepSensorSlotMillis(any()) } returns Result.success(Unit)
        coEvery { stepRepository.updateLastStepSensor(any()) } returns Result.success(Unit)

        assertTrue(useCase(100L).isSuccess)

        coVerify(exactly = 1) { stepRepository.updateLastStepSensorSlotMillis(slot) }
    }

    @Test
    fun `칸 저장이 실패하면 센서 값을 쓰지 않고 실패로 돌려준다`() = runTest {
        every { stepRepository.getLastStepSensorDate() } returns flowOf(today)
        every { stepRepository.getLastStepSensorSlotMillis() } returns flowOf(null)
        coEvery { stepRepository.updateLastStepSensorSlotMillis(any()) } returns Result.failure(IllegalStateException())

        assertTrue(useCase(100L).isFailure)

        coVerify(exactly = 0) { stepRepository.updateLastStepSensor(any()) }
    }
}
