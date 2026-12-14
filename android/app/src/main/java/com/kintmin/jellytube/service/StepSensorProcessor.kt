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
        todayLastSavedMillis: Long?,
        bootMillis: Long,
        onStepDelta: (Int) -> Unit,
    ) {
        // prevStepSensor는 in-memory 캐시로, 서비스 시작 직후에는 항상 null
        val isNewlyStartedForeground = prevStepSensor == null
        if (isNewlyStartedForeground) {
            val delta = when {
                todayLastSavedStepSensor != null -> {
                    if (newStepSensor >= todayLastSavedStepSensor) {
                        (newStepSensor - todayLastSavedStepSensor).toInt()  // 서비스 꺼짐 ~ 재시작: 센서 기반 복원
                    } else {
                        // 마지막 칸의 걸음은 DB 에 없고 이 값에만 있다. 새 센서 값으로 덮어쓰이기 전에 남긴다.
                        // 저장 시각을 남기기 전 버전의 값이면 언제 걸었는지 몰라 부팅 직전에 둔다.
                        // 다시 시작해도 같은 행을 덮어쓰도록, 시작마다 몇 ms 흔들리는 bootMillis 를 칸으로 자른다.
                        onBackupSensor(
                            todayLastSavedStepSensor,
                            todayLastSavedMillis ?: (truncateToUnitMillis(bootMillis, getTimeZone()) - 1),
                        )
                        newStepSensor.toInt()  // 센서 리셋(재부팅)으로 간주. 리셋 이후 누적값 전체를 delta로
                    }
                }
                // Known Issue: 오늘 기준점이 없다면 (자정에 Foreground가 안 켜져 있었다면), 당일 걸음수는 누락될 수 있음.
                else -> {
                    if (bootMillis >= todayStartMillis(currentMillis)) {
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
