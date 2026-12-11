package com.kintmin.jellytube.service

import com.kintmin.domain.step.StepSlot
import com.kintmin.domain.step.model.LastStepSensor
import com.kintmin.domain.step.usecase.CalculateStepCountUseCase
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import com.kintmin.domain.step.model.StepData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.time.Instant

class StepSensorProcessorTest {

    private val utc: TimeZone = TimeZone.UTC
    private val backupUnit = StepSlot.MILLIS

    // 테스트 기준일은 2024-01-15.
    // 부팅이 어제 이전이면 오늘 기준점이 없을 때 오늘 몫을 산정할 수 없다.
    private val bootBeforeToday: Long =
        LocalDateTime(2024, 1, 14, 20, 0, 0, 0).toInstant(utc).toEpochMilliseconds()

    // 부팅이 오늘이면 센서 누적값 전체가 오늘 걸음수다.
    private val bootToday: Long =
        LocalDateTime(2024, 1, 15, 1, 0, 0, 0).toInstant(utc).toEpochMilliseconds()

    private val stepDeltaCalls = mutableListOf<Int>()
    private val forceBackupCalls = mutableListOf<Pair<Long, Long>>()
    private val backupSensorCalls = mutableListOf<Pair<Long, Long>>()
    private val savedRows = mutableListOf<Pair<Long, Long>>()
    private val writes = mutableListOf<Write>()
    private var dailyResetCount = 0

    private lateinit var processor: StepSensorProcessor

    @Before
    fun setUp() {
        stepDeltaCalls.clear()
        forceBackupCalls.clear()
        backupSensorCalls.clear()
        savedRows.clear()
        writes.clear()
        dailyResetCount = 0
        processor = newProcessor()
    }

    private fun newProcessor(): StepSensorProcessor =
        StepSensorProcessor(
            getTimeZone = { utc },
            onLastStepSensor = { sensor, savedAt -> writes.add(Write.Last(sensor, savedAt)) },
            onBackupSensor = { sensor, saveMillis ->
                savedRows.add(sensor to saveMillis)
                writes.add(Write.Row(sensor, saveMillis))
                val truncated = StepSlot.startMillisOf(saveMillis, utc)
                if (truncated == saveMillis) {
                    backupSensorCalls.add(sensor to saveMillis)
                } else {
                    forceBackupCalls.add(sensor to saveMillis)
                }
            },
            onDailyReset = { dailyResetCount++ },
        )

    private fun utcMillis(hour: Int, minute: Int, second: Int = 0): Long =
        LocalDateTime(2024, 1, 15, hour, minute, second, 0).toInstant(utc).toEpochMilliseconds()

    private fun ldt(millis: Long): kotlinx.datetime.LocalDateTime =
        Instant.fromEpochMilliseconds(millis).toLocalDateTime(utc)

    // ─── truncateToUnitMillis ────────────────────────────────────────────────

    @Test
    fun `00시 00분 00초는 00시 00분 버킷에 속한다`() {
        val result = ldt(processor.truncateToUnitMillis(utcMillis(0, 0, 0), utc))
        assertEquals(0, result.hour)
        assertEquals(0, result.minute)
        assertEquals(0, result.second)
    }

    @Test
    fun `00시 29분 59초는 경계 직전으로 00시 00분 버킷에 속한다`() {
        val result = ldt(processor.truncateToUnitMillis(utcMillis(0, 29, 59), utc))
        assertEquals(0, result.hour)
        assertEquals(0, result.minute)
    }

    @Test
    fun `00시 30분 00초는 00시 30분 버킷 정각이다`() {
        val result = ldt(processor.truncateToUnitMillis(utcMillis(0, 30, 0), utc))
        assertEquals(0, result.hour)
        assertEquals(30, result.minute)
    }

    @Test
    fun `23시 59분 59초는 23시 30분 버킷에 속한다`() {
        val result = ldt(processor.truncateToUnitMillis(utcMillis(23, 59, 59), utc))
        assertEquals(23, result.hour)
        assertEquals(30, result.minute)
    }

    @Test
    fun `truncate 결과의 초와 나노초는 항상 0이다`() {
        val result = ldt(processor.truncateToUnitMillis(utcMillis(9, 47, 33), utc))
        assertEquals(0, result.second)
        assertEquals(0, result.nanosecond)
    }

    // ─── updateStep: 첫 이벤트 및 재부팅 감지 ────────────────────────────

    @Test
    fun `prevSensor가 null이면(hasNoPrevSensor) forceBackup이 호출된다`() {
        processor.updateStep(null, 100L, utcMillis(9, 15), todayLastSaved = null, bootMillis = bootBeforeToday, bootId = null) {
            stepDeltaCalls.add(it)
        }

        assertEquals(1, forceBackupCalls.size)
        assertEquals(0, stepDeltaCalls.size)
    }

    // ─── updateStep: lastSavedStepSensor delta 복원 ──────────────────────

    @Test
    fun `재시작 케이스 - newSensor가 lastSaved 이상이면 차이만큼 delta가 호출된다`() {
        processor.updateStep(null, 5350L, utcMillis(9, 15), todayLastSaved = LastStepSensor(5300L, null, null), bootMillis = bootBeforeToday, bootId = null) {
            stepDeltaCalls.add(it)
        }

        assertEquals(listOf(50), stepDeltaCalls)
        assertEquals(1, forceBackupCalls.size)
    }

    @Test
    fun `재부팅 케이스 - newSensor가 lastSaved 미만이면 newSensor 자체가 delta로 호출된다`() {
        processor.updateStep(null, 100L, utcMillis(9, 15), todayLastSaved = LastStepSensor(5300L, null, null), bootMillis = bootToday, bootId = null) {
            stepDeltaCalls.add(it)
        }

        assertEquals(listOf(100), stepDeltaCalls)
        assertEquals(listOf(5300L to bootToday - 1, 0L to bootToday), savedRows.take(2))
    }

    @Test
    fun `lastSavedStepSensor가 null이면 delta 복원 없이 forceBackup만 호출된다`() {
        processor.updateStep(null, 5350L, utcMillis(9, 15), todayLastSaved = null, bootMillis = bootBeforeToday, bootId = null) {
            stepDeltaCalls.add(it)
        }

        assertEquals(0, stepDeltaCalls.size)
        assertEquals(1, forceBackupCalls.size)
    }

    @Test
    fun `newSensor와 lastSaved가 같으면 delta가 0이라 stepDelta는 호출되지 않는다`() {
        processor.updateStep(null, 5300L, utcMillis(9, 15), todayLastSaved = LastStepSensor(5300L, null, null), bootMillis = bootBeforeToday, bootId = null) {
            stepDeltaCalls.add(it)
        }

        assertEquals(0, stepDeltaCalls.size)
        assertEquals(1, forceBackupCalls.size)
    }

    @Test
    fun `prevSensor가 null이 아니면 lastSavedStepSensor가 있어도 delta 복원이 적용되지 않는다`() {
        processor.updateStep(5000L, 5350L, utcMillis(9, 15), todayLastSaved = LastStepSensor(5300L, null, null), bootMillis = bootBeforeToday, bootId = null) {
            stepDeltaCalls.add(it)
        }

        // 일반 delta(5350 - 5000 = 350)만 호출, forceBackup 없음
        assertEquals(listOf(350), stepDeltaCalls)
        assertEquals(0, forceBackupCalls.size)
    }

    @Test
    fun `정상 이벤트에서 stepDelta가 누적된다`() {
        processor.updateStep(100L, 250L, utcMillis(9, 5), todayLastSaved = null, bootMillis = bootBeforeToday, bootId = null) {
            stepDeltaCalls.add(it)
        }

        assertEquals(listOf(150), stepDeltaCalls)
        assertEquals(0, forceBackupCalls.size)
    }

    // ─── backupStepSensor: 버킷 중복 방지 ───────────────────────────────

    @Test
    fun `같은 버킷 내 두 번 이벤트는 onBackupSensor가 1회만 호출된다`() {
        processor.updateStep(100L, 110L, utcMillis(9, 5), todayLastSaved = null, bootMillis = bootBeforeToday, bootId = null) {
            stepDeltaCalls.add(it)
        }
        processor.updateStep(110L, 120L, utcMillis(9, 10), todayLastSaved = null, bootMillis = bootBeforeToday, bootId = null) {
            stepDeltaCalls.add(it)
        }

        assertEquals(1, backupSensorCalls.size)
    }

    @Test
    fun `버킷이 바뀔 때마다 onBackupSensor가 호출된다`() {
        processor.updateStep(100L, 110L, utcMillis(9, 5), todayLastSaved = null, bootMillis = bootBeforeToday, bootId = null) {
            stepDeltaCalls.add(it)
        }
        processor.updateStep(110L, 120L, utcMillis(9, 35), todayLastSaved = null, bootMillis = bootBeforeToday, bootId = null) {
            stepDeltaCalls.add(it)
        }
        processor.updateStep(120L, 130L, utcMillis(10, 5), todayLastSaved = null, bootMillis = bootBeforeToday, bootId = null) {
            stepDeltaCalls.add(it)
        }

        assertEquals(3, backupSensorCalls.size)
    }

    @Test
    fun `lastBackupUnitMillis가 null일 때 첫 버킷 변경 시 saveMillis는 currentUnitMillis다`() {
        val eventMillis = utcMillis(9, 35)
        processor.updateStep(100L, 120L, eventMillis, todayLastSaved = null, bootMillis = bootBeforeToday, bootId = null) {
            stepDeltaCalls.add(it)
        }

        val expectedSaveMillis = processor.truncateToUnitMillis(eventMillis, utc)
        assertEquals(expectedSaveMillis, backupSensorCalls.first().second)
    }

    @Test
    fun `backupStepSensor에 저장되는 값은 prevStepSensor다`() {
        processor.updateStep(100L, 150L, utcMillis(9, 5), todayLastSaved = null, bootMillis = bootBeforeToday, bootId = null) {
            stepDeltaCalls.add(it)
        }
        processor.updateStep(150L, 200L, utcMillis(9, 35), todayLastSaved = null, bootMillis = bootBeforeToday, bootId = null) {
            stepDeltaCalls.add(it)
        }

        assertEquals(150L, backupSensorCalls.last().first)
    }

    @Test
    fun `saveMillis는 lastBackupUnitMillis에 backupUnit을 더한 값이다`() {
        processor.updateStep(100L, 110L, utcMillis(9, 5), todayLastSaved = null, bootMillis = bootBeforeToday, bootId = null) { // lastBackupUnitMillis = 09:00
            stepDeltaCalls.add(it)
        }
        processor.updateStep(110L, 120L, utcMillis(9, 35), todayLastSaved = null, bootMillis = bootBeforeToday, bootId = null) { // saveMillis = 09:00 + 30min = 09:30
            stepDeltaCalls.add(it)
        }

        val expected = processor.truncateToUnitMillis(utcMillis(9, 0), utc) + backupUnit
        assertEquals(expected, backupSensorCalls.last().second)
    }

    // ─── forceBackup 후 버킷 skip ───────────────────────────────────────

    @Test
    fun `forceBackup 직후 같은 버킷 이벤트에서 onBackupSensor가 호출되지 않는다`() {
        processor.updateStep(null, 50L, utcMillis(9, 15), todayLastSaved = null, bootMillis = bootBeforeToday, bootId = null) { // forceBackup, lastBackupUnitMillis = 09:30
            stepDeltaCalls.add(it)
        }

        processor.updateStep(50L, 80L, utcMillis(9, 20), todayLastSaved = null, bootMillis = bootBeforeToday, bootId = null) { // 09:30 버킷 → skip
            stepDeltaCalls.add(it)
        }

        assertEquals(0, backupSensorCalls.size)
    }

    @Test
    fun `forceBackup 직후 다음 버킷 이벤트에서 onBackupSensor가 호출되고 prevStepSensor가 저장된다`() {
        processor.updateStep(null, 50L, utcMillis(9, 15), todayLastSaved = null, bootMillis = bootBeforeToday, bootId = null) { // forceBackup, lastBackupUnitMillis=09:00
            stepDeltaCalls.add(it)
        }
        processor.updateStep(50L, 100L, utcMillis(9, 32), todayLastSaved = null, bootMillis = bootBeforeToday, bootId = null) { // 09:30 버킷 → 저장, prevSensor=50
            stepDeltaCalls.add(it)
        }
        processor.updateStep(100L, 150L, utcMillis(10, 2), todayLastSaved = null, bootMillis = bootBeforeToday, bootId = null) { // 10:00 버킷 → 저장, prevSensor=100
            stepDeltaCalls.add(it)
        }

        assertEquals(2, backupSensorCalls.size)
        assertEquals(50L, backupSensorCalls[0].first)
        assertEquals(100L, backupSensorCalls[1].first)
    }

    // ─── 자정 경계 ───────────────────────────────────────────────────────

    @Test
    fun `00시 00분~29분 버킷 이벤트에서 onDailyReset이 호출되고 onBackupSensor는 호출되지 않는다`() {
        processor.backupStepSensor(stepSensor = 1000L, currentMillis = utcMillis(0, 15))

        assertEquals(1, dailyResetCount)
        assertEquals(0, backupSensorCalls.size)
    }

    @Test
    fun `서비스 재시작 시 자정 버킷이어도 onDailyReset은 호출되지 않는다`() {
        // 서비스의 DailyResetMark 는 시작 시 오늘로 초기화되므로 항상 no-op
        processor.updateStep(null, 50L, utcMillis(0, 15), todayLastSaved = null, bootMillis = bootBeforeToday, bootId = null) {
            stepDeltaCalls.add(it)
        }

        assertEquals(0, dailyResetCount)
        assertEquals(1, forceBackupCalls.size)
    }

    @Test
    fun `forceBackupWithCurrentTime을 자정 버킷 시각으로 직접 호출해도 onDailyReset은 호출되지 않는다`() {
        processor.forceBackupWithCurrentTime(stepSensor = 1000L, currentMillis = utcMillis(0, 15))

        assertEquals(0, dailyResetCount)
    }

    // ─── 서비스 재시작 (재부팅 없음) ────────────────────────────────────

    @Test
    fun `서비스 재시작 후 첫 이벤트는 prevSensor가 null(날짜 불일치 포함)이므로 forceBackup이 호출된다`() {
        processor.updateStep(null, 2000L, utcMillis(9, 5), todayLastSaved = null, bootMillis = bootBeforeToday, bootId = null) {
            stepDeltaCalls.add(it)
        }

        assertEquals(1, forceBackupCalls.size)
        assertEquals(0, stepDeltaCalls.size)
    }

    // ─── 기준점이 없을 때의 부팅 시점 판정 ──────────────────────────────

    @Test
    fun `기준점이 없고 부팅이 오늘이면 센서 누적값 전체가 delta로 호출된다`() {
        processor.updateStep(null, 150L, utcMillis(9, 15), todayLastSaved = null, bootMillis = bootToday, bootId = null) {
            stepDeltaCalls.add(it)
        }

        assertEquals(listOf(150), stepDeltaCalls)
        assertEquals(1, forceBackupCalls.size)
    }

    @Test
    fun `기준점이 없고 부팅이 오늘이어도 센서가 0이면 delta는 호출되지 않는다`() {
        processor.updateStep(null, 0L, utcMillis(9, 15), todayLastSaved = null, bootMillis = bootToday, bootId = null) {
            stepDeltaCalls.add(it)
        }

        assertEquals(0, stepDeltaCalls.size)
        assertEquals(1, forceBackupCalls.size)
    }

    @Test
    fun `기준점이 없고 부팅이 어제 이전이면 지난 날들의 걸음이 섞이지 않도록 delta가 호출되지 않는다`() {
        processor.updateStep(null, 80166L, utcMillis(9, 15), todayLastSaved = null, bootMillis = bootBeforeToday, bootId = null) {
            stepDeltaCalls.add(it)
        }

        assertEquals(0, stepDeltaCalls.size)
        assertEquals(1, forceBackupCalls.size)
    }

    /**
     * Android 15(API 35)부터 앱이 Stopped 상태에서 해제되면 ACTION_BOOT_COMPLETED가 다시 전달된다.
     * 강제종료 후 첫 실행이 대표 사례로, 재부팅이 아니므로 센서는 리셋되지 않는다.
     * 이때 기준점과 센서값이 같으므로 delta는 0이어야 한다.
     */
    @Test
    fun `강제종료 후 재시작으로 센서값이 기준점과 같으면 누적값이 더해지지 않는다`() {
        processor.updateStep(null, 80166L, utcMillis(9, 15), todayLastSaved = LastStepSensor(80166L, null, null), bootMillis = bootBeforeToday, bootId = null) {
            stepDeltaCalls.add(it)
        }

        assertEquals(0, stepDeltaCalls.size)
        assertEquals(1, forceBackupCalls.size)
    }

    // ─── 재부팅 판정 ─────────────────────────────────────────────────────

    private val boot = utcMillis(5, 53)
    private val beforeReboot = LastStepSensor(stepSensor = 74060L, savedAtMillis = utcMillis(2, 37), bootId = "A")

    @Test
    fun `부팅 식별자가 같으면 기준점을 읽은 시각이 계산된 부팅 시각보다 앞서도 재부팅이 아니다`() {
        // 시계를 앞으로 옮기면 지금 시각에서 가동 시간을 뺀 부팅 시각도 뒤로 밀린다.
        processor.updateStep(null, 74100L, utcMillis(10, 3), todayLastSaved = beforeReboot, bootMillis = boot, bootId = "A") {
            stepDeltaCalls.add(it)
        }

        assertEquals(listOf(40), stepDeltaCalls)
        assertEquals(listOf(Write.Last(74100L, utcMillis(10, 3)), Write.Row(74100L, utcMillis(10, 3))), writes)
    }

    @Test
    fun `부팅 식별자가 다르면 부팅 뒤 기준점보다 많이 걸었어도 재부팅으로 센다`() {
        processor.updateStep(null, 600L, utcMillis(10, 3), todayLastSaved = LastStepSensor(500L, utcMillis(2, 37), "A"), bootMillis = boot, bootId = "B") {
            stepDeltaCalls.add(it)
        }

        assertEquals(listOf(600), stepDeltaCalls)
    }

    @Test
    fun `같은 부팅인데 센서가 줄었으면 부팅 없는 리셋으로 보고 지금 직전을 리셋 시각으로 센다`() {
        val now = utcMillis(10, 3)
        processor.updateStep(null, 100L, now, todayLastSaved = beforeReboot, bootMillis = bootBeforeToday, bootId = "A") {
            stepDeltaCalls.add(it)
        }

        assertEquals(listOf(100), stepDeltaCalls)
        assertEquals(Write.Row(74060L, utcMillis(2, 37)), writes[0])
        assertEquals(Write.Row(0L, now - 1), writes[1])
    }

    @Test
    fun `다른 부팅 기준점인데 부팅이 오늘 전이면 지난 날짜에 행을 남기지 않고 더하지 않는다`() {
        processor.updateStep(null, 500L, utcMillis(10, 3), todayLastSaved = beforeReboot, bootMillis = bootBeforeToday, bootId = "B") {
            stepDeltaCalls.add(it)
        }

        assertEquals(0, stepDeltaCalls.size)
        assertEquals(listOf(Write.Last(500L, utcMillis(10, 3)), Write.Row(500L, utcMillis(10, 3))), writes)
    }

    @Test
    fun `부팅 식별자를 모르면 부팅이 기준점을 읽은 뒤일 때 많이 걸었어도 재부팅으로 센다`() {
        processor.updateStep(null, 74100L, utcMillis(10, 3), todayLastSaved = beforeReboot, bootMillis = boot, bootId = null) {
            stepDeltaCalls.add(it)
        }

        assertEquals(listOf(74100), stepDeltaCalls)
        assertEquals(Write.Row(74060L, utcMillis(2, 37)), writes[0])
        assertEquals(Write.Row(0L, boot), writes[1])
    }

    @Test
    fun `부팅 식별자를 모르고 부팅이 기준점을 읽기 전이면 차이만 더한다`() {
        processor.updateStep(null, 74100L, utcMillis(10, 3), todayLastSaved = beforeReboot, bootMillis = bootBeforeToday, bootId = null) {
            stepDeltaCalls.add(it)
        }

        assertEquals(listOf(40), stepDeltaCalls)
    }

    @Test
    fun `시각도 식별자도 없는 기준점은 센서가 줄었을 때만 재부팅으로 본다`() {
        processor.updateStep(null, 74100L, utcMillis(10, 3), todayLastSaved = LastStepSensor(74060L, null, null), bootMillis = boot, bootId = null) {
            stepDeltaCalls.add(it)
        }

        assertEquals(listOf(40), stepDeltaCalls)
    }

    // ─── 재부팅 직전 걸음 복원 ──────────────────────────────────────────

    @Test
    fun `재부팅이면 기준점을 읽은 시각의 복원 행, 부팅 시각의 0, 마지막 센서 값, 현재 행 순으로 남긴다`() {
        processor.updateStep(null, 5L, utcMillis(10, 3), todayLastSaved = beforeReboot, bootMillis = boot, bootId = "B") {
            stepDeltaCalls.add(it)
        }

        assertEquals(
            listOf(
                Write.Row(74060L, utcMillis(2, 37)),
                Write.Row(0L, boot),
                Write.Last(5L, utcMillis(10, 3)),
                Write.Row(5L, utcMillis(10, 3)),
            ),
            writes,
        )
        assertEquals(listOf(5), stepDeltaCalls)
    }

    @Test
    fun `계산된 부팅 시각이 기준점을 읽은 시각보다 앞서면 0 을 그 뒤에 남긴다`() {
        // 0 이 기준점보다 앞서면 끊겼을 때 읽는 쪽이 기준점을 낡았다고 보지 못한다.
        val skewedBoot = utcMillis(2, 30)
        processor.updateStep(null, 5L, utcMillis(10, 3), todayLastSaved = beforeReboot, bootMillis = skewedBoot, bootId = "B") {}

        assertEquals(Write.Row(74060L, utcMillis(2, 37)), writes[0])
        assertEquals(Write.Row(0L, utcMillis(2, 37) + 1), writes[1])
    }

    @Test
    fun `시각이 없는 이전 버전 기준점이면 부팅 직전에 남겨 합계를 맞춘다`() {
        processor.updateStep(null, 0L, utcMillis(10, 3), todayLastSaved = LastStepSensor(74060L, null, null), bootMillis = boot, bootId = "B") {
            stepDeltaCalls.add(it)
        }

        assertEquals(Write.Row(74060L, boot - 1), writes[0])
        assertEquals(Write.Row(0L, boot), writes[1])
    }

    @Test
    fun `기준점이 없고 부팅이 오늘이면 부팅 시각에 0 을 남긴다`() {
        processor.updateStep(null, 150L, utcMillis(9, 15), todayLastSaved = null, bootMillis = bootToday, bootId = "B") {
            stepDeltaCalls.add(it)
        }

        assertEquals(Write.Row(0L, bootToday), writes.first())
    }

    @Test
    fun `이어지는 이벤트는 마지막 센서 값을 칸 경계 행보다 먼저 남긴다`() {
        processor.updateStep(100L, 110L, utcMillis(9, 5), todayLastSaved = null, bootMillis = bootBeforeToday, bootId = "B") {}
        processor.updateStep(110L, 120L, utcMillis(9, 35), todayLastSaved = null, bootMillis = bootBeforeToday, bootId = "B") {}

        assertEquals(Write.Last(120L, utcMillis(9, 35)), writes[2])
        assertEquals(Write.Row(110L, utcMillis(9, 30)), writes[3])
    }

    // ─── 쓰기가 어디서 끊겨도 합계가 맞다 ───────────────────────────────

    /** 재부팅 전 DB: 자정 마감, 2:30 칸 첫 걸음 때 "직전+30분" 으로 찍힌 행. 그 뒤 10걸음은 기준점에만 있다. */
    private val rowsBeforeReboot = mapOf(utcMillis(0, 0) to 74042L, utcMillis(2, 0) to 74050L)

    @Test
    fun `재부팅 뒤 첫 시작의 쓰기가 어디서 끊겨도 다시 시작하면 알림과 그래프가 실제 걸음과 같다`() {
        assertEveryCrashRecovers(
            rows = rowsBeforeReboot, saved = beforeReboot, bootMillis = boot, bootId = "B",
            first = 5L to utcMillis(10, 3), second = 12L to utcMillis(10, 20), stepsBefore = 18,
        )
    }

    @Test
    fun `기준점과 같은 칸에서 재부팅해도 쓰기가 어디서 끊겨도 합계가 맞다`() {
        assertEveryCrashRecovers(
            rows = mapOf(utcMillis(0, 0) to 4000L, utcMillis(9, 0) to 4900L),
            saved = LastStepSensor(5000L, utcMillis(9, 5), "A"), bootMillis = utcMillis(9, 10), bootId = "B",
            first = 30L to utcMillis(9, 12), second = 50L to utcMillis(9, 20), stepsBefore = 1000,
        )
    }

    @Test
    fun `시각을 채운 이전 버전 기준점으로 재부팅한 뒤 쓰기가 어디서 끊겨도 합계가 맞다`() {
        // 이전 버전 기준점은 시작 때 부팅 직전 시각으로 채워지고, 부팅 식별자는 없다.
        assertEveryCrashRecovers(
            rows = rowsBeforeReboot, saved = LastStepSensor(74060L, boot - 1, null), bootMillis = boot, bootId = "B",
            first = 5L to utcMillis(10, 3), second = 12L to utcMillis(10, 20), stepsBefore = 18,
        )
    }

    @Test
    fun `부팅 없이 센서가 리셋된 뒤 쓰기가 어디서 끊겨도 합계가 맞다`() {
        assertEveryCrashRecovers(
            rows = rowsBeforeReboot, saved = beforeReboot, bootMillis = bootBeforeToday, bootId = "A",
            first = 5L to utcMillis(10, 3), second = 12L to utcMillis(10, 20), stepsBefore = 18,
        )
    }

    @Test
    fun `기준점과 같은 칸에서 부팅 없이 센서가 리셋돼도 쓰기가 어디서 끊겨도 합계가 맞다`() {
        assertEveryCrashRecovers(
            rows = mapOf(utcMillis(0, 0) to 4000L, utcMillis(9, 0) to 4900L),
            saved = LastStepSensor(5000L, utcMillis(9, 5), "A"), bootMillis = bootBeforeToday, bootId = "A",
            first = 30L to utcMillis(9, 12), second = 50L to utcMillis(9, 20), stepsBefore = 1000,
        )
    }

    @Test
    fun `재부팅 없는 재시작의 쓰기가 어디서 끊겨도 다시 시작하면 알림과 그래프가 실제 걸음과 같다`() {
        assertEveryCrashRecovers(
            rows = mapOf(utcMillis(0, 0) to 1000L, utcMillis(9, 0) to 1100L),
            saved = LastStepSensor(1120L, utcMillis(9, 5), "A"), bootMillis = bootBeforeToday, bootId = "A",
            first = 1150L to utcMillis(9, 40), second = 1170L to utcMillis(9, 50), stepsBefore = 120, sensorAtStepsBefore = 1120L,
        )
    }

    /**
     * 첫 시작의 쓰기를 0개부터 전부까지 차례로 끊고, 그 상태에서 다시 시작한다.
     * 끊긴 직후 보이는 합계는 첫 이벤트를 반영했거나 아직 안 했거나 둘 중 하나여야 하고, 다시 시작한 뒤에는 실제 걸음과 같아야 한다.
     */
    private fun assertEveryCrashRecovers(
        rows: Map<Long, Long>,
        saved: LastStepSensor,
        bootMillis: Long,
        bootId: String,
        first: Pair<Long, Long>,
        second: Pair<Long, Long>,
        stepsBefore: Int,
        sensorAtStepsBefore: Long = 0L,
    ) {
        writes.clear()
        newProcessor().updateStep(null, first.first, first.second, todayLastSaved = saved, bootMillis = bootMillis, bootId = bootId) {}
        val firstStartWrites = writes.toList()
        val expected = stepsBefore + (second.first - sensorAtStepsBefore).toInt()

        for (done in 0..firstStartWrites.size) {
            val store = Store(rows, saved, bootId).apply { applyAll(firstStartWrites.take(done)) }
            val shownAfterCrash = store.count()
            val firstShown = stepsBefore + (first.first - sensorAtStepsBefore).toInt()
            assertTrue("끊긴 뒤 $done: $shownAfterCrash", shownAfterCrash == stepsBefore || shownAfterCrash == firstShown)

            writes.clear()
            var notification = shownAfterCrash
            newProcessor().updateStep(null, second.first, second.second, todayLastSaved = store.last, bootMillis = bootMillis, bootId = bootId) {
                notification += it
            }
            store.applyAll(writes)

            assertEquals("끊긴 뒤 $done 알림", expected, notification)
            assertEquals("끊긴 뒤 $done 그래프", expected, store.count())
        }
    }

    private sealed interface Write {
        data class Row(val sensor: Long, val millis: Long) : Write
        data class Last(val sensor: Long, val savedAtMillis: Long) : Write
    }

    /** DB 행과 마지막 센서 값. 세는 방식은 알림·그래프가 쓰는 것과 같다. */
    private inner class Store(rows: Map<Long, Long>, var last: LastStepSensor?, private val bootId: String) {
        private val rows = rows.toMutableMap()

        fun applyAll(writes: List<Write>) {
            writes.forEach {
                when (it) {
                    is Write.Row -> rows[it.millis] = it.sensor
                    is Write.Last -> last = LastStepSensor(it.sensor, it.savedAtMillis, bootId)
                }
            }
        }

        fun count(): Int {
            val records = rows.toSortedMap().map { StepData(it.key, it.value) }
            val latest = last?.takeUnless { it.isBehind(records) }
            return CalculateStepCountUseCase()(records.map { it.stepSensor } + listOfNotNull(latest?.stepSensor))
        }
    }
}
