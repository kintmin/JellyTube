package com.kintmin.jellytube.service

import com.kintmin.domain.extension.startOfDayMillis
import kotlin.time.Instant
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

class StepSensorProcessor(
    private val backupUnitMillis: Long,
    private val getTimeZone: () -> TimeZone,
    private val onBackupSensor: (stepSensor: Long, saveMillis: Long) -> Unit,
    private val onDailyReset: () -> Unit,
) {

    var lastBackupUnitMillis: Long? = null

    /**
     * https://source.android.com/docs/core/interaction/sensors/sensor-types#step_counter
     * https://source.android.com/docs/core/interaction/sensors/report-modes#on-change
     *
     * 걸음수 센서는 Reporting-mode: On-change 이고, 센서에 register할 때 무조건 1번 이벤트를 받는다.
     * (변경으로 인한 트리거가 아닌 활성화로 인한 트리거)
     */
    fun updateStep(
        prevStepSensor: Long?,
        newStepSensor: Long,
        currentMillis: Long,
        todayLastSavedStepSensor: Long?,
        todayLastSavedSlotMillis: Long?,
        bootMillis: Long,
        onStepDelta: (Int) -> Unit,
    ) {
        // prevStepSensor는 in-memory 캐시로, 서비스 시작 직후에는 항상 null
        val isNewlyStartedForeground = prevStepSensor == null
        if (isNewlyStartedForeground) {
            val isBootedToday = bootMillis >= todayStartMillis(currentMillis)
            val delta = when {
                todayLastSavedStepSensor != null -> {
                    val lastSlotEndMillis = todayLastSavedSlotMillis?.plus(backupUnitMillis)
                    // 값만으로는 부팅 뒤 기준점보다 많이 걸었을 때를 못 가른다. 마지막 칸이 부팅 전에 끝났으면 그 자체로 재부팅이다.
                    val isRebooted = newStepSensor < todayLastSavedStepSensor ||
                        (lastSlotEndMillis != null && lastSlotEndMillis <= bootMillis)
                    if (isRebooted) {
                        // 기준점은 마지막 칸 안의 걸음을 담은 유일한 값이고 곧 새 센서 값으로 덮어써진다. 그래프는 DB 만 읽는다.
                        if (lastSlotEndMillis != null) {
                            onBackupSensor(todayLastSavedStepSensor, minOf(lastSlotEndMillis, bootMillis - 1))
                        }
                        if (isBootedToday) onBackupSensor(0L, bootMillis)
                        newStepSensor.toInt()  // 리셋 이후 누적값 전체를 delta로
                    } else {
                        (newStepSensor - todayLastSavedStepSensor).toInt()  // 서비스 꺼짐 ~ 재시작: 센서 기반 복원
                    }
                }
                // Known Issue: 오늘 기준점이 없다면 (자정에 Foreground가 안 켜져 있었다면), 당일 걸음수는 누락될 수 있음.
                else -> {
                    if (isBootedToday) {
                        onBackupSensor(0L, bootMillis)
                        newStepSensor.toInt()   // 부팅이 오늘이면, 부팅 이후 누적값 전체를 delta로 (부팅 전 걸음수는 누락)
                    } else {
                        0   // 기준점도 없고 부팅도 어제 이전이면 센서 누적값 중 오늘 몫을 알 수 없다. (완전 누락)
                    }
                }
            }
            if (delta > 0) onStepDelta(delta)
            forceBackupWithCurrentTime(newStepSensor, currentMillis)
        } else {
            val stepDelta = (newStepSensor - prevStepSensor).toInt()
            onStepDelta(stepDelta)
            backupStepSensor(
                stepSensor = prevStepSensor,
                currentMillis = currentMillis,
            )
        }
    }

    fun forceBackupWithCurrentTime(stepSensor: Long, currentMillis: Long) {
        onBackupSensor(stepSensor, currentMillis)

        // 같은 버킷 내 중복 저장 방지 기준점을 현재 버킷으로 설정.
        val currentUnitMillis = truncateToUnitMillis(currentMillis, getTimeZone())
        lastBackupUnitMillis = currentUnitMillis
    }

    /** 버킷이 점프될 수 있다. */
    fun backupStepSensor(stepSensor: Long, currentMillis: Long) {
        val timeZone = getTimeZone()
        val currentUnitMillis = truncateToUnitMillis(currentMillis, timeZone)
        val currentUnitLdt = Instant.fromEpochMilliseconds(currentUnitMillis).toLocalDateTime(timeZone)

        val lastBackup = lastBackupUnitMillis
        if (lastBackup != null && currentUnitMillis <= lastBackup) return

        val saveMillis = lastBackupUnitMillis?.let { it + backupUnitMillis } ?: currentUnitMillis

        if (currentUnitLdt.hour == 0 && currentUnitLdt.minute == 0) {
            onDailyReset()
        } else {
            onBackupSensor(stepSensor, saveMillis)
        }

        lastBackupUnitMillis = currentUnitMillis
    }

    private fun todayStartMillis(currentMillis: Long): Long {
        val timeZone = getTimeZone()
        return Instant.fromEpochMilliseconds(currentMillis)
            .toLocalDateTime(timeZone)
            .date
            .startOfDayMillis(timeZone)
    }

    fun truncateToUnitMillis(millis: Long, timeZone: TimeZone): Long {
        val unitMinutes = (backupUnitMillis / 60_000L).toInt()
        val ldt = Instant.fromEpochMilliseconds(millis).toLocalDateTime(timeZone)
        val truncatedMinute = (ldt.minute / unitMinutes) * unitMinutes
        val truncatedLdt = LocalDateTime(ldt.year, ldt.month, ldt.day, ldt.hour, truncatedMinute, 0, 0)
        return truncatedLdt.toInstant(timeZone).toEpochMilliseconds()
    }
}
