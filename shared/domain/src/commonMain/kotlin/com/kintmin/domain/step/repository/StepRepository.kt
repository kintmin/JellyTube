package com.kintmin.domain.step.repository

import com.kintmin.domain.step.model.StepData
import kotlinx.coroutines.flow.Flow

interface StepRepository {

    fun getAccelerateStep(): Flow<Int?>

    suspend fun updateAccelerateStep(newStep: Int): Result<Unit>

    suspend fun insertStepSensor(stepData: StepData): Result<Unit>
    suspend fun replaceStepRow(oldRawCreatedTime: Long, stepData: StepData): Result<Unit>
    /** [startMillis]~[endMillis](양끝 포함)의 기록을 지우고 [stepDataList] 로 바꾼다. */
    suspend fun replaceStepSensors(startMillis: Long, endMillis: Long, stepDataList: List<StepData>): Result<Unit>
    suspend fun getLastStepDataSince(startMillis: Long): Result<StepData?>
    suspend fun getStepDataListByDate(date: String): Result<List<StepData>>
    fun getStepDataListByDateFlow(date: String): Flow<List<StepData>>
    fun getStepDataListInRangeFlow(startMillis: Long, endMillis: Long): Flow<List<StepData>>
}
