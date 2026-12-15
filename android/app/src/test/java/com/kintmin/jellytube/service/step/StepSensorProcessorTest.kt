package com.kintmin.jellytube.service.step

import com.kintmin.domain.step_count.model.StepData
import com.kintmin.domain.step_count.repository.StepRepository
import com.kintmin.domain.step_count.usecase.BackupStepSensorUseCase
import com.kintmin.domain.step_count.usecase.CalculateStepCountUseCase
import com.kintmin.domain.step_count.usecase.GetLastStepDataSinceUseCase
import com.kintmin.domain.step_count.usecase.WriteSlotRowUseCase
import io.mockk.mockk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StepSensorProcessorTest {

    private val utc = TimeZone.UTC
    private val rows = sortedMapOf<Long, StepData>()
    private val repository = InMemoryStepRepository(rows)

    private fun at(hour: Int, minute: Int, day: Int = 9): Long =
        LocalDateTime(2026, 12, day, hour, minute, 0, 0).toInstant(utc).toEpochMilliseconds()

    private val todayStart = at(0, 0)

    /** 새 처리기 = 새 프로세스. 메모리의 slot행 표식이 비어 있다. */
    private fun newProcess() = StepSensorProcessor(
        getTimeZone = { utc },
        getLastStepDataSinceUseCase = GetLastStepDataSinceUseCase(repository, mockk(relaxed = true)),
        backupStepSensorUseCase = BackupStepSensorUseCase(repository, mockk(relaxed = true)),
        writeSlotRowUseCase = WriteSlotRowUseCase(repository, mockk(relaxed = true)),
    )

    private fun graphTotal() = CalculateStepCountUseCase()(rows.values.map { it.stepSensor })

    // ─── 시작 고정행 판정 ─────────────────────────────────────────────

    @Test
    fun `오늘 마지막 행 뒤에 재부팅했으면 부팅 시각에 0 을 먼저 둔다`() {
        val result = startFixedRows(100, at(9, 15), at(9, 0), todayStart, Result.success(at(8, 40)))

        assertEquals(listOf(StepData(at(9, 0), 0), StepData(at(9, 15), 100)), result)
    }

    @Test
    fun `재부팅하지 않았으면 현재 값만 둔다`() {
        val result = startFixedRows(5350, at(9, 15), at(7, 0, day = 8), todayStart, Result.success(at(8, 40)))

        assertEquals(listOf(StepData(at(9, 15), 5350)), result)
    }

    @Test
    fun `오늘 행이 없어도 부팅이 오늘이면 부팅 시각에 0 을 둔다`() {
        val result = startFixedRows(150, at(9, 15), at(8, 0), todayStart, Result.success(null))

        assertEquals(listOf(StepData(at(8, 0), 0), StepData(at(9, 15), 150)), result)
    }

    @Test
    fun `오늘 행이 없고 부팅이 어제 이전이면 현재 값만 둔다`() {
        val result = startFixedRows(80166, at(9, 15), at(20, 0, day = 8), todayStart, Result.success(null))

        assertEquals(listOf(StepData(at(9, 15), 80166)), result)
    }

    @Test
    fun `시계가 뒤로 가 부팅 시각이 마지막 행보다 앞이면 0 을 두지 않는다`() {
        // 재부팅 전 시계가 빨라 14:00 에 남겼고, 부팅 뒤 시계가 맞춰져 지금이 09:15 다.
        val result = startFixedRows(100, at(9, 15), at(9, 0), todayStart, Result.success(at(14, 0)))

        assertEquals(listOf(StepData(at(9, 15), 100)), result)
    }

    @Test
    fun `마지막 행을 읽지 못하면 0 을 두지 않는다`() {
        val result = startFixedRows(100, at(9, 15), at(9, 0), todayStart, Result.failure(IllegalStateException()))

        assertEquals(listOf(StepData(at(9, 15), 100)), result)
    }

    // ─── 행이 쌓이는 모양 ─────────────────────────────────────────────

    @Test
    fun `시작 고정행은 이어지는 slot행이 지우지 않는다`() = runTest {
        val process = newProcess()
        process.start(100, at(9, 5), bootMillis = at(7, 0, day = 8))
        process.onStepSensorChanged(110, at(9, 10))
        process.onStepSensorChanged(120, at(9, 20))

        assertEquals(listOf(at(9, 5), at(9, 20)), rows.keys.toList())
        assertEquals(100L, rows.getValue(at(9, 5)).stepSensor)
    }

    @Test
    fun `시계가 바뀌면 그 시각에 고정행을 남기고 slot행을 끊는다`() = runTest {
        val process = newProcess()
        process.start(100, at(9, 1), bootMillis = at(7, 0, day = 8))
        process.onStepSensorChanged(110, at(9, 5))
        process.onClockChanged(115, at(9, 10))
        process.onStepSensorChanged(120, at(9, 15))
        process.onStepSensorChanged(130, at(9, 20))

        assertEquals(listOf(at(9, 1), at(9, 5), at(9, 10), at(9, 20)), rows.keys.toList())
        assertEquals(115L, rows.getValue(at(9, 10)).stepSensor)
    }

    @Test
    fun `재부팅 직전 걸음과 부팅 뒤 걸음이 모두 그래프에 들어간다`() = runTest {
        // 12/9: 02:00 뒤에 걸은 10걸음(74050→74060)이 마지막 칸에 있던 채 05:53 에 재부팅됐다.
        rows[at(0, 0)] = StepData(at(0, 0), 74042)
        val beforeReboot = newProcess()
        beforeReboot.start(74050, at(2, 0), bootMillis = at(20, 0, day = 8))
        beforeReboot.onStepSensorChanged(74060, at(2, 40))

        val afterReboot = newProcess()
        val started = afterReboot.start(30, at(10, 3), bootMillis = at(5, 53))

        assertTrue(started.insertedBootZero)
        assertEquals(18 + 30, graphTotal())
    }

    @Test
    fun `재부팅 없이 서비스만 다시 뜨면 그 사이 걸음을 이어서 센다`() = runTest {
        val first = newProcess()
        first.start(5000, at(8, 0), bootMillis = at(20, 0, day = 8))
        first.onStepSensorChanged(5300, at(8, 40))

        val restarted = newProcess()
        val started = restarted.start(5350, at(9, 15), bootMillis = at(20, 0, day = 8))

        assertFalse(started.insertedBootZero)
        assertEquals(350, graphTotal())
    }

    private class InMemoryStepRepository(private val rows: MutableMap<Long, StepData>) : StepRepository {
        override suspend fun insertStepSensor(stepData: StepData): Result<Unit> {
            rows[stepData.rawCreatedTime] = stepData
            return Result.success(Unit)
        }

        override suspend fun replaceStepRow(oldRawCreatedTime: Long, stepData: StepData): Result<Unit> {
            rows.remove(oldRawCreatedTime)
            return insertStepSensor(stepData)
        }

        override suspend fun getLastStepDataSince(startMillis: Long): Result<StepData?> =
            Result.success(rows.values.lastOrNull { it.rawCreatedTime >= startMillis })

        override fun getAccelerateStep(): Flow<Int?> = TODO()
        override suspend fun updateAccelerateStep(newStep: Int): Result<Unit> = TODO()
        override suspend fun replaceStepSensors(startMillis: Long, endMillis: Long, stepDataList: List<StepData>): Result<Unit> = TODO()
        override suspend fun getStepDataListByDate(date: String): Result<List<StepData>> = TODO()
        override fun getStepDataListByDateFlow(date: String): Flow<List<StepData>> = TODO()
        override fun getIsStepEnabledFlow(): Flow<Boolean> = TODO()
        override suspend fun updateIsStepEnabled(value: Boolean): Result<Unit> = TODO()
        override fun getStepDataListInRangeFlow(startMillis: Long, endMillis: Long): Flow<List<StepData>> = TODO()
    }
}
