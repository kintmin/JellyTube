package com.kintmin.jellytube.service

import com.kintmin.domain.extension.startOfDayMillis
import com.kintmin.domain.step.SlotRowMark
import com.kintmin.domain.step.model.StepData
import com.kintmin.domain.step.usecase.BackupStepSensorUseCase
import com.kintmin.domain.step.usecase.GetLastStepDataSinceUseCase
import com.kintmin.domain.step.usecase.WriteSlotRowUseCase
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * https://source.android.com/docs/core/interaction/sensors/sensor-types#step_counter
 * https://source.android.com/docs/core/interaction/sensors/report-modes#on-change
 *
 * 걸음수 센서는 Reporting-mode: On-change 이고, 센서에 register할 때 무조건 1번 이벤트를 받는다.
 * (변경으로 인한 트리거가 아닌 활성화로 인한 트리거) 그 첫 값이 [start] 로 간다.
 */
class StepSensorProcessor(
    private val getTimeZone: () -> TimeZone,
    private val getLastStepDataSinceUseCase: GetLastStepDataSinceUseCase,
    private val backupStepSensorUseCase: BackupStepSensorUseCase,
    private val writeSlotRowUseCase: WriteSlotRowUseCase,
) {

    private val mark = SlotRowMark()

    suspend fun start(firstStepSensor: Long, nowMillis: Long, bootMillis: Long): StepMeasureStart {
        val timeZone = getTimeZone()
        val todayStartMillis = Instant.fromEpochMilliseconds(nowMillis).toLocalDateTime(timeZone).date.startOfDayMillis(timeZone)
        val todayLastRowMillis = getLastStepDataSinceUseCase(todayStartMillis).map { it?.rawCreatedTime }

        val rows = startFixedRows(firstStepSensor, nowMillis, bootMillis, todayStartMillis, todayLastRowMillis, timeZone.id)
        rows.forEach { backupStepSensorUseCase(it.stepSensor, it.rawCreatedTime, it.timeZoneId) }
        mark.split()

        return StepMeasureStart(
            todayLastRowMillis = todayLastRowMillis.getOrNull(),
            insertedBootZero = rows.size > 1,
        )
    }

    suspend fun onStepSensorChanged(stepSensor: Long, nowMillis: Long) {
        writeSlotRowUseCase(mark, nowMillis, stepSensor, getTimeZone())
    }

    suspend fun onClockChanged(stepSensor: Long, nowMillis: Long) {
        backupStepSensorUseCase(stepSensor, nowMillis, getTimeZone().id)
        mark.split()
    }
}

data class StepMeasureStart(
    val todayLastRowMillis: Long?,
    val insertedBootZero: Boolean,
)

/**
 * 걸음수 센서는 재부팅할 때만 0 으로 돌아간다. 그래서 부팅 시각의 값은 0 이다.
 * https://source.android.com/docs/core/interaction/sensors/sensor-types#step_counter
 *
 * 0 은 확실할 때만 둔다 — 있는 행 앞에 놓이면 그 행의 누적값이 통째로 걸음이 된다.
 */
internal fun startFixedRows(
    firstStepSensor: Long,
    nowMillis: Long,
    bootMillis: Long,
    todayStartMillis: Long,
    todayLastRowMillis: Result<Long?>,
    timeZoneId: String,
): List<StepData> {
    val rebootedSinceLastRow = todayLastRowMillis.fold(
        onSuccess = { bootMillis > (it ?: todayStartMillis) },
        onFailure = { false },
    )
    val firstRow = StepData(rawCreatedTime = nowMillis, stepSensor = firstStepSensor, timeZoneId = timeZoneId)
    return if (rebootedSinceLastRow) {
        listOf(StepData(rawCreatedTime = bootMillis, stepSensor = 0L), firstRow)
    } else {
        listOf(firstRow)
    }
}
