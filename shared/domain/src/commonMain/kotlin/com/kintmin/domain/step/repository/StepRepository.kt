package com.kintmin.domain.step.repository

import com.kintmin.domain.step.model.LastStepSensor
import com.kintmin.domain.step.model.StepData
import kotlinx.coroutines.flow.Flow

interface StepRepository {

    /** 네 값을 한 스냅샷에서 읽는다. 저장된 날짜가 [today] 가 아니면 null 이다. */
    fun getLastStepSensorForToday(today: String): Flow<LastStepSensor?>
    fun getLastStepSensorDate(): Flow<String?>
    fun getAccelerateStep(): Flow<Int?>

    suspend fun updateLastStepSensor(newSensor: Long): Result<Unit>
    suspend fun updateLastStepSensorDate(date: String): Result<Unit>
    /**
     * 네 값을 한 번에 쓴다. 일부만 쓰이면 칸이 센서 값보다 낡아 재부팅 판정과 복원 위치가 어긋난다.
     * [bootId] 가 null 이면 지운다 — 남겨 두면 이전 부팅의 식별자가 새 센서 값과 짝지어진다.
     */
    suspend fun updateLastStepSensorAtSlot(stepSensor: Long, date: String, slotStartMillis: Long, bootId: String?): Result<Unit>
    suspend fun updateAccelerateStep(newStep: Int): Result<Unit>

    /** 걸음 데이터를 쌓은 기기. 다른 기기의 센서 값은 이 기기의 기준이 될 수 없다. */
    fun getStepDeviceId(): Flow<String?>
    suspend fun updateStepDeviceId(deviceId: String): Result<Unit>
    /**
     * 걸음 기록과 마지막 센서 값을 지우고 [deviceId] 를 남긴다. 기록을 먼저 지우고 나머지를 한 번에 써서, 중간에 끊겨도
     * 다음 시작에 다시 지운다 — 식별자가 먼저 바뀌면 남은 기록이 이 기기 것으로 굳는다.
     */
    suspend fun clearStepDataForDevice(deviceId: String): Result<Unit>

    suspend fun insertStepSensor(rawCreatedTime: Long, stepSensor: Long): Result<Unit>
    /** [startMillis]~[endMillis](양끝 포함)의 기록을 지우고 [stepDataList] 로 바꾼다. */
    suspend fun replaceStepSensors(startMillis: Long, endMillis: Long, stepDataList: List<StepData>): Result<Unit>
    suspend fun getStepDataListByDate(date: String): Result<List<StepData>>
    fun getStepDataListByDateFlow(date: String): Flow<List<StepData>>
    fun getStepDataListInRangeFlow(startMillis: Long, endMillis: Long): Flow<List<StepData>>
}