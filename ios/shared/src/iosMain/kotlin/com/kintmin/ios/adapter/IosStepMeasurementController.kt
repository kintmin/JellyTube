package com.kintmin.ios.adapter

import com.kintmin.domain.extension.startOfDayMillis
import com.kintmin.domain.extension.todayLocalDate
import com.kintmin.domain.step.SlotRowMark
import com.kintmin.domain.step.model.StepData
import com.kintmin.domain.step.usecase.BackupStepSensorUseCase
import com.kintmin.domain.step.usecase.ReplaceStepSensorsUseCase
import com.kintmin.domain.step.usecase.WriteSlotRowUseCase
import com.kintmin.ios.step.StepSlotSchedule
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.DebugLog
import com.kintmin.presentation.port.StepMeasurementController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlin.coroutines.resume
import kotlin.time.Clock
import platform.CoreMotion.CMAuthorizationStatusAuthorized
import platform.CoreMotion.CMPedometer
import platform.Foundation.NSDate
import platform.Foundation.NSTimeIntervalSince1970

/** 소급 조회로 메울 날짜 수. `CMPedometer` 가 들고 있는 최대치(7일)라 더 늘려도 비어 온다. */
private const val BACKFILL_DAYS = 7

/**
 * `CMPedometer` 기반 걸음수 측정. 적는 시점과 값은 [StepSlotSchedule] 이 정한다.
 *
 * 모션 코프로세서가 앱과 무관하게 걸음을 기록하고 소급 조회가 되므로 상시 실행이 필요 없다.
 * 켤 때 지나간 구간을 메우고 떠 있는 동안만 실시간으로 잇는다.
 */
internal class IosStepMeasurementController(
    private val backupStepSensorUseCase: BackupStepSensorUseCase,
    private val replaceStepSensorsUseCase: ReplaceStepSensorsUseCase,
    private val writeSlotRowUseCase: WriteSlotRowUseCase,
    private val appLog: AppLog,
) : StepMeasurementController {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val pedometer = CMPedometer()

    private var isRunning = false

    private var liveDayStartMillis: Long? = null
    private var lastWrittenBoundaryMillis: Long? = null

    private val slotRowMark = SlotRowMark()

    override fun start() {
        if (isRunning) return
        // 권한 요청은 설정 화면이 한다. 여기서 창을 띄우지 않는다.
        val isAvailable = CMPedometer.isStepCountingAvailable()
        val status = CMPedometer.authorizationStatus()
        appLog.sendDebugLog(
            DebugLog(LogTag.STEP_COUNT, "start available=$isAvailable status=$status"),
        )
        if (!isAvailable || status != CMAuthorizationStatusAuthorized) return

        isRunning = true
        scope.launch {
            backfill()
            startLiveUpdates()
        }
    }

    override fun stop() {
        if (!isRunning) return

        isRunning = false
        liveDayStartMillis = null
        lastWrittenBoundaryMillis = null
        scope.launch { slotRowMark.fix() }
        pedometer.stopPedometerUpdates()
    }

    /** 소급하는 날은 [StepSlotSchedule.ownedRange] 를 통째로 iPhone 값으로 바꾼다. */
    private suspend fun backfill() {
        val timeZone = TimeZone.currentSystemDefault()
        val today = todayLocalDate(timeZone)
        val nowMillis = Clock.System.now().toEpochMilliseconds()

        days@ for (dayOffset in (BACKFILL_DAYS - 1) downTo 0) {
            val dayStartMillis = today.minus(dayOffset, DateTimeUnit.DAY).startOfDayMillis(timeZone)
            val points = StepSlotSchedule.forDay(dayStartMillis, nowMillis)

            val stepDataList = mutableListOf<StepData>()
            for (point in points) {
                val queryUntilMillis = point.queryUntilMillis
                // 하루를 다 읽지 못하면 그날은 손대지 않는다. 일부만 적으면 지운 나머지가 사라진다.
                val steps = if (queryUntilMillis == null) {
                    0L
                } else {
                    cumulativeStepsSince(dayStartMillis, queryUntilMillis) ?: continue@days
                }
                stepDataList += StepData(rawCreatedTime = point.rawCreatedTime, stepSensor = steps)
            }

            val range = StepSlotSchedule.ownedRange(dayStartMillis)
            replaceStepSensorsUseCase(range.first, range.last, stepDataList)

            if (dayOffset == 0) {
                lastWrittenBoundaryMillis = StepSlotSchedule.boundaries(dayStartMillis, dayStartMillis, nowMillis).lastOrNull()
            }
        }
    }

    private fun startLiveUpdates() {
        val timeZone = TimeZone.currentSystemDefault()
        val dayStartMillis = todayLocalDate(timeZone).startOfDayMillis(timeZone)
        liveDayStartMillis = dayStartMillis

        pedometer.startPedometerUpdatesFromDate(dayStartMillis.toNSDate()) { data, _ ->
            val cumulative = data?.numberOfSteps?.longValue ?: return@startPedometerUpdatesFromDate
            scope.launch { onLiveUpdate(cumulative) }
        }
    }

    private suspend fun onLiveUpdate(cumulativeSinceDayStart: Long) {
        val timeZone = TimeZone.currentSystemDefault()
        val dayStartMillis = todayLocalDate(timeZone).startOfDayMillis(timeZone)

        // 자정을 넘겼다. 누적 기준이 바뀌었으므로 어제를 마감하고 다시 건다.
        if (dayStartMillis != liveDayStartMillis) {
            stop()
            start()
            return
        }

        writeSlotRowUseCase(slotRowMark, Clock.System.now().toEpochMilliseconds(), cumulativeSinceDayStart, timeZone)
        writeCrossedBoundaries(dayStartMillis)
    }

    private suspend fun writeCrossedBoundaries(dayStartMillis: Long) {
        val boundaries = StepSlotSchedule.boundaries(
            dayStartMillis = dayStartMillis,
            afterMillis = lastWrittenBoundaryMillis ?: dayStartMillis,
            nowMillis = Clock.System.now().toEpochMilliseconds(),
        )

        for (boundaryMillis in boundaries) {
            val cumulative = cumulativeStepsSince(dayStartMillis, boundaryMillis) ?: return
            backupStepSensorUseCase(stepSensor = cumulative, rawCreatedTime = boundaryMillis)
            lastWrittenBoundaryMillis = boundaryMillis
        }
    }

    private suspend fun cumulativeStepsSince(fromMillis: Long, toMillis: Long): Long? =
        suspendCancellableCoroutine { continuation ->
            pedometer.queryPedometerDataFromDate(fromMillis.toNSDate(), toMillis.toNSDate()) { data, _ ->
                continuation.resume(data?.numberOfSteps?.longValue)
            }
        }
}

private fun Long.toNSDate(): NSDate =
    NSDate(timeIntervalSinceReferenceDate = this / 1000.0 - NSTimeIntervalSince1970)
