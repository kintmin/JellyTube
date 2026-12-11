package com.kintmin.domain.step.usecase

import com.kintmin.domain.extension.parseBasicIsoDate
import com.kintmin.domain.extension.startOfDayMillis
import com.kintmin.domain.step.StepSlot
import com.kintmin.domain.step.model.LastStepSensor
import com.kintmin.domain.step.model.StepData
import com.kintmin.domain.step.repository.StepRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.TimeZone

class GetHalfHourlyStepsUseCase constructor(
    private val stepRepository: StepRepository,
    private val calculateStepCountUseCase: CalculateStepCountUseCase,
) {

    operator fun invoke(date: String): Flow<List<Int>> {
        return combine(
            stepRepository.getStepDataListByDateFlow(date),
            stepRepository.getLastStepSensorForToday(date),
        ) { stepDataList, latestStepSensor ->
            val mergedStepDataList = mergeLatestStepSensorIfNeeded(
                stepDataList = stepDataList,
                latestStepSensor = latestStepSensor,
            )
            calculateHalfHourlySteps(date, mergedStepDataList)
        }
    }

    private fun mergeLatestStepSensorIfNeeded(
        stepDataList: List<StepData>,
        latestStepSensor: LastStepSensor?,
    ): List<StepData> {
        if (latestStepSensor == null || latestStepSensor.isBehind(stepDataList, TimeZone.currentSystemDefault())) return stepDataList

        return stepDataList.toMutableList().apply {
            add(
                StepData(
                    rawCreatedTime = kotlin.time.Clock.System.now().toEpochMilliseconds(),
                    stepSensor = latestStepSensor.stepSensor,
                )
            )
        }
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
