package com.kintmin.jellytube.service

import com.kintmin.domain.step.StepSlot
import com.kintmin.domain.step.usecase.CalculateStepCountUseCase
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import org.junit.Assert.assertEquals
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
    private var dailyResetCount = 0

    private lateinit var processor: StepSensorProcessor

    @Before
    fun setUp() {
        stepDeltaCalls.clear()
        forceBackupCalls.clear()
        backupSensorCalls.clear()
        dailyResetCount = 0
        processor = StepSensorProcessor(
            backupUnitMillis = backupUnit,
            getTimeZone = { utc },
            onBackupSensor = { sensor, saveMillis ->
                val truncated = processor.truncateToUnitMillis(saveMillis, utc)
                if (truncated == saveMillis) {
                    backupSensorCalls.add(sensor to saveMillis)
                } else {
                    forceBackupCalls.add(sensor to saveMillis)
                }
            },
            onDailyReset = { dailyResetCount++ },
        )
    }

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
        processor.updateStep(null, 100L, utcMillis(9, 15), todayLastSavedStepSensor = null, todayLastSavedMillis = null, bootMillis = bootBeforeToday) {
            stepDeltaCalls.add(it)
        }

        assertEquals(1, forceBackupCalls.size)
        assertEquals(0, stepDeltaCalls.size)
    }

    // ─── updateStep: lastSavedStepSensor delta 복원 ──────────────────────

    @Test
    fun `재시작 케이스 - newSensor가 lastSaved 이상이면 차이만큼 delta가 호출된다`() {
        processor.updateStep(null, 5350L, utcMillis(9, 15), todayLastSavedStepSensor = 5300L, todayLastSavedMillis = null, bootMillis = bootBeforeToday) {
            stepDeltaCalls.add(it)
        }

        assertEquals(listOf(50), stepDeltaCalls)
        assertEquals(1, forceBackupCalls.size)
    }

    @Test
    fun `재부팅 케이스 - newSensor가 lastSaved 미만이면 newSensor 자체가 delta로 호출된다`() {
        processor.updateStep(null, 100L, utcMillis(9, 15), todayLastSavedStepSensor = 5300L, todayLastSavedMillis = utcMillis(8, 40), bootMillis = bootBeforeToday) {
            stepDeltaCalls.add(it)
        }

        assertEquals(listOf(100), stepDeltaCalls)
    }

    @Test
    fun `재부팅 케이스 - 덮어쓰기 전에 lastSaved 를 그 저장 시각에 남긴다`() {
        processor.updateStep(null, 100L, utcMillis(9, 15), todayLastSavedStepSensor = 5300L, todayLastSavedMillis = utcMillis(8, 40), bootMillis = bootBeforeToday) {}

        assertEquals(listOf(5300L to utcMillis(8, 40), 100L to utcMillis(9, 15)), forceBackupCalls)
    }

    @Test
    fun `재부팅 케이스 - lastSaved 의 저장 시각을 모르면 부팅 직전에 남긴다`() {
        processor.updateStep(null, 100L, utcMillis(9, 15), todayLastSavedStepSensor = 5300L, todayLastSavedMillis = null, bootMillis = utcMillis(5, 53)) {}

        assertEquals(listOf(5300L to utcMillis(5, 30) - 1, 100L to utcMillis(9, 15)), forceBackupCalls)
    }

    @Test
    fun `재부팅 케이스 - 같은 부팅에서 다시 시작해도 lastSaved 는 같은 시각에 남는다`() {
        // 서비스는 bootMillis 를 두 시계를 따로 읽어 계산하므로 시작할 때마다 몇 ms 흔들린다.
        processor.updateStep(null, 100L, utcMillis(9, 15), todayLastSavedStepSensor = 5300L, todayLastSavedMillis = null, bootMillis = utcMillis(5, 53)) {}
        processor.updateStep(null, 120L, utcMillis(9, 20), todayLastSavedStepSensor = 5300L, todayLastSavedMillis = null, bootMillis = utcMillis(5, 53) + 3) {}

        assertEquals(forceBackupCalls[0], forceBackupCalls[2])
    }

    @Test
    fun `재부팅 뒤 그래프 합계가 알림 숫자와 같다`() {
        // 마지막 칸의 10걸음(74050→74060)이 DataStore 에만 있던 채 재부팅됐다.
        val rows = mutableListOf(utcMillis(0, 0) to 74042L, utcMillis(2, 0) to 74050L)
        val notificationBeforeRestart = CalculateStepCountUseCase()(rows.map { it.second } + 74060L)
        val restarted = StepSensorProcessor(
            backupUnitMillis = backupUnit,
            getTimeZone = { utc },
            onBackupSensor = { sensor, saveMillis -> rows += saveMillis to sensor },
            onDailyReset = {},
        )
        var delta = 0
        restarted.updateStep(null, 0L, utcMillis(10, 3), todayLastSavedStepSensor = 74060L, todayLastSavedMillis = utcMillis(2, 40), bootMillis = utcMillis(5, 53)) {
            delta += it
        }

        val graphTotal = CalculateStepCountUseCase()(rows.sortedBy { it.first }.map { it.second } + 0L)
        assertEquals(notificationBeforeRestart + delta, graphTotal)
        assertEquals(18, graphTotal)
    }

    @Test
    fun `lastSavedStepSensor가 null이면 delta 복원 없이 forceBackup만 호출된다`() {
        processor.updateStep(null, 5350L, utcMillis(9, 15), todayLastSavedStepSensor = null, todayLastSavedMillis = null, bootMillis = bootBeforeToday) {
            stepDeltaCalls.add(it)
        }

        assertEquals(0, stepDeltaCalls.size)
        assertEquals(1, forceBackupCalls.size)
    }

    @Test
    fun `newSensor와 lastSaved가 같으면 delta가 0이라 stepDelta는 호출되지 않는다`() {
        processor.updateStep(null, 5300L, utcMillis(9, 15), todayLastSavedStepSensor = 5300L, todayLastSavedMillis = null, bootMillis = bootBeforeToday) {
            stepDeltaCalls.add(it)
        }

        assertEquals(0, stepDeltaCalls.size)
        assertEquals(1, forceBackupCalls.size)
    }

    @Test
    fun `prevSensor가 null이 아니면 lastSavedStepSensor가 있어도 delta 복원이 적용되지 않는다`() {
        processor.updateStep(5000L, 5350L, utcMillis(9, 15), todayLastSavedStepSensor = 5300L, todayLastSavedMillis = null, bootMillis = bootBeforeToday) {
            stepDeltaCalls.add(it)
        }

        // 일반 delta(5350 - 5000 = 350)만 호출, forceBackup 없음
        assertEquals(listOf(350), stepDeltaCalls)
        assertEquals(0, forceBackupCalls.size)
    }

    @Test
    fun `정상 이벤트에서 stepDelta가 누적된다`() {
        processor.updateStep(100L, 250L, utcMillis(9, 5), todayLastSavedStepSensor = null, todayLastSavedMillis = null, bootMillis = bootBeforeToday) {
            stepDeltaCalls.add(it)
        }

        assertEquals(listOf(150), stepDeltaCalls)
        assertEquals(0, forceBackupCalls.size)
    }

    // ─── backupStepSensor: 버킷 중복 방지 ───────────────────────────────

    @Test
    fun `같은 버킷 내 두 번 이벤트는 onBackupSensor가 1회만 호출된다`() {
        processor.updateStep(100L, 110L, utcMillis(9, 5), todayLastSavedStepSensor = null, todayLastSavedMillis = null, bootMillis = bootBeforeToday) {
            stepDeltaCalls.add(it)
        }
        processor.updateStep(110L, 120L, utcMillis(9, 10), todayLastSavedStepSensor = null, todayLastSavedMillis = null, bootMillis = bootBeforeToday) {
            stepDeltaCalls.add(it)
        }

        assertEquals(1, backupSensorCalls.size)
    }

    @Test
    fun `버킷이 바뀔 때마다 onBackupSensor가 호출된다`() {
        processor.updateStep(100L, 110L, utcMillis(9, 5), todayLastSavedStepSensor = null, todayLastSavedMillis = null, bootMillis = bootBeforeToday) {
            stepDeltaCalls.add(it)
        }
        processor.updateStep(110L, 120L, utcMillis(9, 35), todayLastSavedStepSensor = null, todayLastSavedMillis = null, bootMillis = bootBeforeToday) {
            stepDeltaCalls.add(it)
        }
        processor.updateStep(120L, 130L, utcMillis(10, 5), todayLastSavedStepSensor = null, todayLastSavedMillis = null, bootMillis = bootBeforeToday) {
            stepDeltaCalls.add(it)
        }

        assertEquals(3, backupSensorCalls.size)
    }

    @Test
    fun `lastBackupUnitMillis가 null일 때 첫 버킷 변경 시 saveMillis는 currentUnitMillis다`() {
        val eventMillis = utcMillis(9, 35)
        processor.updateStep(100L, 120L, eventMillis, todayLastSavedStepSensor = null, todayLastSavedMillis = null, bootMillis = bootBeforeToday) {
            stepDeltaCalls.add(it)
        }

        val expectedSaveMillis = processor.truncateToUnitMillis(eventMillis, utc)
        assertEquals(expectedSaveMillis, backupSensorCalls.first().second)
    }

    @Test
    fun `backupStepSensor에 저장되는 값은 prevStepSensor다`() {
        processor.updateStep(100L, 150L, utcMillis(9, 5), todayLastSavedStepSensor = null, todayLastSavedMillis = null, bootMillis = bootBeforeToday) {
            stepDeltaCalls.add(it)
        }
        processor.updateStep(150L, 200L, utcMillis(9, 35), todayLastSavedStepSensor = null, todayLastSavedMillis = null, bootMillis = bootBeforeToday) {
            stepDeltaCalls.add(it)
        }

        assertEquals(150L, backupSensorCalls.last().first)
    }

    @Test
    fun `saveMillis는 lastBackupUnitMillis에 backupUnit을 더한 값이다`() {
        processor.updateStep(100L, 110L, utcMillis(9, 5), todayLastSavedStepSensor = null, todayLastSavedMillis = null, bootMillis = bootBeforeToday) { // lastBackupUnitMillis = 09:00
            stepDeltaCalls.add(it)
        }
        processor.updateStep(110L, 120L, utcMillis(9, 35), todayLastSavedStepSensor = null, todayLastSavedMillis = null, bootMillis = bootBeforeToday) { // saveMillis = 09:00 + 30min = 09:30
            stepDeltaCalls.add(it)
        }

        val expected = processor.truncateToUnitMillis(utcMillis(9, 0), utc) + backupUnit
        assertEquals(expected, backupSensorCalls.last().second)
    }

    // ─── forceBackup 후 버킷 skip ───────────────────────────────────────

    @Test
    fun `forceBackup 직후 같은 버킷 이벤트에서 onBackupSensor가 호출되지 않는다`() {
        processor.updateStep(null, 50L, utcMillis(9, 15), todayLastSavedStepSensor = null, todayLastSavedMillis = null, bootMillis = bootBeforeToday) { // forceBackup, lastBackupUnitMillis = 09:30
            stepDeltaCalls.add(it)
        }

        processor.updateStep(50L, 80L, utcMillis(9, 20), todayLastSavedStepSensor = null, todayLastSavedMillis = null, bootMillis = bootBeforeToday) { // 09:30 버킷 → skip
            stepDeltaCalls.add(it)
        }

        assertEquals(0, backupSensorCalls.size)
    }

    @Test
    fun `forceBackup 직후 다음 버킷 이벤트에서 onBackupSensor가 호출되고 prevStepSensor가 저장된다`() {
        processor.updateStep(null, 50L, utcMillis(9, 15), todayLastSavedStepSensor = null, todayLastSavedMillis = null, bootMillis = bootBeforeToday) { // forceBackup, lastBackupUnitMillis=09:00
            stepDeltaCalls.add(it)
        }
        processor.updateStep(50L, 100L, utcMillis(9, 32), todayLastSavedStepSensor = null, todayLastSavedMillis = null, bootMillis = bootBeforeToday) { // 09:30 버킷 → 저장, prevSensor=50
            stepDeltaCalls.add(it)
        }
        processor.updateStep(100L, 150L, utcMillis(10, 2), todayLastSavedStepSensor = null, todayLastSavedMillis = null, bootMillis = bootBeforeToday) { // 10:00 버킷 → 저장, prevSensor=100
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
        processor.updateStep(null, 50L, utcMillis(0, 15), todayLastSavedStepSensor = null, todayLastSavedMillis = null, bootMillis = bootBeforeToday) {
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
        processor.updateStep(null, 2000L, utcMillis(9, 5), todayLastSavedStepSensor = null, todayLastSavedMillis = null, bootMillis = bootBeforeToday) {
            stepDeltaCalls.add(it)
        }

        assertEquals(1, forceBackupCalls.size)
        assertEquals(0, stepDeltaCalls.size)
    }

    // ─── 기준점이 없을 때의 부팅 시점 판정 ──────────────────────────────

    @Test
    fun `기준점이 없고 부팅이 오늘이면 센서 누적값 전체가 delta로 호출된다`() {
        processor.updateStep(null, 150L, utcMillis(9, 15), todayLastSavedStepSensor = null, todayLastSavedMillis = null, bootMillis = bootToday) {
            stepDeltaCalls.add(it)
        }

        assertEquals(listOf(150), stepDeltaCalls)
        assertEquals(1, forceBackupCalls.size)
    }

    @Test
    fun `기준점이 없고 부팅이 오늘이어도 센서가 0이면 delta는 호출되지 않는다`() {
        processor.updateStep(null, 0L, utcMillis(9, 15), todayLastSavedStepSensor = null, todayLastSavedMillis = null, bootMillis = bootToday) {
            stepDeltaCalls.add(it)
        }

        assertEquals(0, stepDeltaCalls.size)
        assertEquals(1, forceBackupCalls.size)
    }

    @Test
    fun `기준점이 없고 부팅이 어제 이전이면 지난 날들의 걸음이 섞이지 않도록 delta가 호출되지 않는다`() {
        processor.updateStep(null, 80166L, utcMillis(9, 15), todayLastSavedStepSensor = null, todayLastSavedMillis = null, bootMillis = bootBeforeToday) {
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
        processor.updateStep(null, 80166L, utcMillis(9, 15), todayLastSavedStepSensor = 80166L, todayLastSavedMillis = null, bootMillis = bootBeforeToday) {
            stepDeltaCalls.add(it)
        }

        assertEquals(0, stepDeltaCalls.size)
        assertEquals(1, forceBackupCalls.size)
    }
}
