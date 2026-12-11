package com.kintmin.jellytube.service

import com.kintmin.domain.extension.startOfDayMillis
import com.kintmin.domain.step.StepSlot
import com.kintmin.domain.step.model.LastStepSensor
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * [onBackupSensor] 와 [onLastStepSensor] 는 부른 순서대로 끝나야 한다. 어디서 끊겨도 합계가 맞도록
 * 재부팅 복원 행 → 마지막 센서 값 → 그 밖의 행 순으로 부른다. 읽는 쪽은 마지막 센서 값보다 늦은 칸의 행이 있으면 그 값을 버린다.
 */
class StepSensorProcessor(
    private val getTimeZone: () -> TimeZone,
    private val onBackupSensor: (stepSensor: Long, saveMillis: Long) -> Unit,
    private val onLastStepSensor: (stepSensor: Long, slotStartMillis: Long) -> Unit,
    private val onDailyReset: () -> Unit,
) {

    private val backupUnitMillis = StepSlot.MILLIS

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
        todayLastSaved: LastStepSensor?,
        bootMillis: Long,
        bootId: String?,
        onStepDelta: (Int) -> Unit,
    ) {
        // prevStepSensor는 in-memory 캐시로, 서비스 시작 직후에는 항상 null
        val isNewlyStartedForeground = prevStepSensor == null
        if (isNewlyStartedForeground) {
            val todayStartMillis = todayStartMillis(currentMillis)
            val isBootedToday = bootMillis >= todayStartMillis
            val delta = when {
                todayLastSaved != null -> {
                    val savedBootId = todayLastSaved.bootId
                    val isBootChanged = savedBootId != null && bootId != null && savedBootId != bootId
                    // 같은 부팅의 누적 센서는 줄지 않는다. 줄었으면 부팅을 못 읽었거나 부팅 없이 센서가 리셋된 것이다.
                    val isSensorReset = newStepSensor < todayLastSaved.stepSensor
                    when {
                        // 오늘 쓴 기준점이 다른 부팅 것인데 지금 부팅이 오늘 전이면, 그 기준점은 이 기기의 것이 아니다(기기 이전 등).
                        isBootChanged && !isBootedToday -> 0
                        isBootChanged -> {
                            backupBeforeReset(todayLastSaved, resetMillis = bootMillis, todayStartMillis)
                            newStepSensor.toInt()
                        }
                        isSensorReset -> {
                            // 같은 부팅이 확인되면 부팅 없는 리셋이라 시각을 모르므로 지금 직전에 둔다.
                            // 확인할 수 없으면 부팅이 기준점 칸 뒤일 때 그 부팅으로 본다.
                            val isSameBootKnown = savedBootId != null && bootId != null
                            val slotStart = todayLastSaved.slotStartMillis
                            val isResetByBoot = !isSameBootKnown && isBootedToday && (slotStart == null || bootMillis > slotStart)
                            backupBeforeReset(todayLastSaved, resetMillis = if (isResetByBoot) bootMillis else currentMillis - 1, todayStartMillis)
                            newStepSensor.toInt()
                        }
                        else -> (newStepSensor - todayLastSaved.stepSensor).toInt()  // 서비스 꺼짐 ~ 재시작: 센서 기반 복원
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
            // 이 행이 마지막 센서 값보다 먼저 쓰이고 멈추면, 다음 시작이 낡은 기준점으로 이 행의 걸음을 한 번 더 센다.
            onLastStepSensor(newStepSensor, truncateToUnitMillis(currentMillis, getTimeZone()))
            forceBackupWithCurrentTime(newStepSensor, currentMillis)
        } else {
            val stepDelta = (newStepSensor - prevStepSensor).toInt()
            onStepDelta(stepDelta)
            onLastStepSensor(newStepSensor, truncateToUnitMillis(currentMillis, getTimeZone()))
            backupStepSensor(
                stepSensor = prevStepSensor,
                currentMillis = currentMillis,
            )
        }
    }

    /**
     * 기준점은 마지막 칸 안의 걸음을 담은 유일한 값이고 이 뒤 새 센서 값으로 덮어써진다. 그 칸 끝에 남겨야
     * 그래프가 걸음을 그 칸에 놓는다. 칸을 모르면 리셋 직전에 남겨 합계만이라도 맞춘다.
     * 리셋 시각의 0 은 리셋 뒤 서비스가 켜지기 전 걸음의 시작점이다.
     */
    private fun backupBeforeReset(saved: LastStepSensor, resetMillis: Long, todayStartMillis: Long) {
        val slotEndMillis = saved.slotStartMillis?.plus(backupUnitMillis) ?: resetMillis
        val saveMillis = minOf(slotEndMillis, resetMillis - 1)
        if (saveMillis >= todayStartMillis) onBackupSensor(saved.stepSensor, saveMillis)
        onBackupSensor(0L, resetMillis)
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

    fun truncateToUnitMillis(millis: Long, timeZone: TimeZone): Long = StepSlot.startMillisOf(millis, timeZone)
}
