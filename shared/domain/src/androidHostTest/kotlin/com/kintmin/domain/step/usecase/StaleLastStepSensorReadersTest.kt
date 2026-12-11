package com.kintmin.domain.step.usecase

import com.kintmin.domain.extension.startOfDayMillis
import com.kintmin.domain.extension.toBasicIsoString
import com.kintmin.domain.extension.todayLocalDate
import com.kintmin.domain.step.StepSlot
import com.kintmin.domain.step.model.LastStepSensor
import com.kintmin.domain.step.model.StepData
import com.kintmin.domain.step.model.YearMonth
import com.kintmin.domain.step.repository.StepRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

/** 재부팅 복원 행과 부팅 시각의 0 이 쓰이고, 마지막 센서 값은 아직 재부팅 전 값인 채 멈춘 상태. */
class StaleLastStepSensorReadersTest {

    private val timeZone = TimeZone.currentSystemDefault()
    private val today = todayLocalDate(timeZone)
    private val dayStart = today.startOfDayMillis(timeZone)
    private fun at(slot: Int, minuteInSlot: Int = 0) = dayStart + slot * StepSlot.MILLIS + minuteInSlot * 60_000L

    private val records = listOf(
        StepData(at(0), 74042L),
        StepData(at(4), 74050L),            // 02:00
        StepData(at(5, 7), 74060L),         // 02:37 복원 행
        StepData(at(11, 23), 0L),           // 05:53 부팅
    )
    private val stale = LastStepSensor(74060L, savedAtMillis = at(5, 7), bootId = "A")

    private val stepRepository: StepRepository = mockk {
        every { getLastStepSensorForToday(any()) } returns flowOf(stale)
        every { getStepDataListByDateFlow(any()) } returns flowOf(records)
        every { getStepDataListInRangeFlow(any(), any()) } returns flowOf(records)
    }

    @Test
    fun `시간별 그래프는 낡은 마지막 센서 값을 이어 붙이지 않는다`() = runTest {
        val slots = GetHalfHourlyStepsUseCase(stepRepository, CalculateStepCountUseCase())(today.toBasicIsoString()).first()

        assertEquals(10, slots[5])
        assertEquals(18, slots.sum())
    }

    @Test
    fun `월간 합계는 낡은 마지막 센서 값을 이어 붙이지 않는다`() = runTest {
        val daily = GetMonthlyDailyStepsUseCase(stepRepository, CalculateStepCountUseCase())(YearMonth(today.year, today.month)).first()

        assertEquals(18, daily[today])
    }
}
