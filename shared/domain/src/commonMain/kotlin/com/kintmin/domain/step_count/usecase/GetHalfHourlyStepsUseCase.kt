package com.kintmin.domain.step_count.usecase

import com.kintmin.domain.common.parseBasicIsoDate
import com.kintmin.domain.common.startOfDayMillis
import com.kintmin.domain.step_count.model.StepData
import com.kintmin.domain.step_count.repository.StepRepository
import com.kintmin.domain.step_count.rule.StepSlot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.TimeZone

class GetHalfHourlyStepsUseCase constructor(
    private val stepRepository: StepRepository,
    private val calculateStepCountUseCase: CalculateStepCountUseCase,
) {

    operator fun invoke(date: String): Flow<List<Int>> {
        return stepRepository.getStepDataListByDateFlow(date).map { calculateHalfHourlySteps(date, it) }
    }

    private fun calculateHalfHourlySteps(date: String, stepDataList: List<StepData>): List<Int> {
        if (stepDataList.isEmpty()) {
            return List(StepSlot.PER_DAY) { 0 }
        }

        val timeZone = TimeZone.currentSystemDefault()
        val targetDate = date.parseBasicIsoDate()
        val dayStartMillis = targetDate.startOfDayMillis(timeZone)

        val sortedData = stepDataList.sortedBy { it.rawCreatedTime }

        return List(StepSlot.PER_DAY) { slot ->
            val bucketStart = dayStartMillis + (slot * StepSlot.MILLIS)
            val bucketEnd = bucketStart + StepSlot.MILLIS

            val bucketData = sortedData
                .asSequence()
                .filter { it.rawCreatedTime in bucketStart..bucketEnd }
                .toList()

            if (slot == 0) {
                calculateStepCountUseCase(bucketData.map { it.stepSensor })
            } else {
                if (bucketData.isEmpty()) {
                    0
                } else {
                    val isFirstDataAtSlotStart = bucketData.first().rawCreatedTime == bucketStart
                    val previousSensor = if (isFirstDataAtSlotStart) {
                        null
                    } else {
                        sortedData
                            .lastOrNull { it.rawCreatedTime < bucketStart }
                            ?.stepSensor
                    }

                    val sensorsForSlot = if (previousSensor != null) {
                        listOf(previousSensor) + bucketData.map { it.stepSensor }
                    } else {
                        bucketData.map { it.stepSensor }
                    }

                    calculateStepCountUseCase(sensorsForSlot)
                }
            }
        }
    }
}
