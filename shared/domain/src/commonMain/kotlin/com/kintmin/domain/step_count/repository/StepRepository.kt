package com.kintmin.domain.step_count.repository

import com.kintmin.domain.step_count.model.StepData
import kotlinx.coroutines.flow.Flow

interface StepRepository {

    fun getAccelerateStep(): Flow<Int?>

    suspend fun updateAccelerateStep(newStep: Int): Result<Unit>

    suspend fun insertStepSensor(stepData: StepData): Result<Unit>
    suspend fun replaceStepRow(oldRawCreatedTime: Long, stepData: StepData): Result<Unit>
    suspend fun replaceStepSensors(startMillis: Long, endMillis: Long, stepDataList: List<StepData>): Result<Unit>
    suspend fun getLastStepDataSince(startMillis: Long): Result<StepData?>
    suspend fun getStepDataListByDate(date: String): Result<List<StepData>>
    fun getStepDataListByDateFlow(date: String): Flow<List<StepData>>
    fun getStepDataListInRangeFlow(startMillis: Long, endMillis: Long): Flow<List<StepData>>

    fun getIsStepEnabledFlow(): Flow<Boolean>
    suspend fun updateIsStepEnabled(value: Boolean): Result<Unit>
}
