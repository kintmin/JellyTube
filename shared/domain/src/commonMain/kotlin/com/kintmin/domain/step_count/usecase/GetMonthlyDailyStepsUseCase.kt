package com.kintmin.domain.step_count.usecase

import com.kintmin.domain.common.startOfDayMillis
import com.kintmin.domain.step_count.model.StepData
import com.kintmin.domain.step_count.model.YearMonth
import com.kintmin.domain.step_count.repository.StepRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus

class GetMonthlyDailyStepsUseCase constructor(
    private val stepRepository: StepRepository,
    private val calculateStepCountUseCase: CalculateStepCountUseCase,
) {

    operator fun invoke(yearMonth: YearMonth): Flow<Map<LocalDate, Int>> {
        val timeZone = TimeZone.currentSystemDefault()

        val monthStart = yearMonth.atDay(1).startOfDayMillis(timeZone)
        val monthEnd = yearMonth.atEndOfMonth.plus(1, DateTimeUnit.DAY).startOfDayMillis(timeZone)

        return stepRepository.getStepDataListInRangeFlow(monthStart, monthEnd).map { allStepData ->
            buildDailyStepMap(yearMonth, allStepData, timeZone)
        }
    }

    private fun buildDailyStepMap(
        yearMonth: YearMonth,
        allStepData: List<StepData>,
        timeZone: TimeZone,
    ): Map<LocalDate, Int> {
        val dailyStepMap = mutableMapOf<LocalDate, Int>()

        for (day in 1..yearMonth.lengthOfMonth) {
            val date = yearMonth.atDay(day)
            val dayStart = date.startOfDayMillis(timeZone)
            val dayEnd = date.plus(1, DateTimeUnit.DAY).startOfDayMillis(timeZone)

            val stepDataList = allStepData.filter {
                it.rawCreatedTime in dayStart..dayEnd
            }

            val sensors = stepDataList
                .sortedBy { it.rawCreatedTime }
                .map { it.stepSensor }

            dailyStepMap[date] = calculateStepCountUseCase(sensors)
        }

        return dailyStepMap
    }
}
