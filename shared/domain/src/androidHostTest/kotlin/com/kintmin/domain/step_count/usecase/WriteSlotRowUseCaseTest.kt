package com.kintmin.domain.step_count.usecase

import com.kintmin.domain.step_count.model.StepData
import com.kintmin.domain.step_count.repository.StepRepository
import com.kintmin.domain.step_count.rule.SlotRowMark
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.junit.Assert.assertEquals
import org.junit.Test

class WriteSlotRowUseCaseTest {

    private val utc = TimeZone.UTC
    private val rows = sortedMapOf<Long, StepData>()
    private val repository = FakeRowRepository(rows)
    private val useCase = WriteSlotRowUseCase(repository, mockk(relaxed = true))

    private fun at(hour: Int, minute: Int, second: Int = 0): Long =
        LocalDateTime(2026, 12, 9, hour, minute, second, 0).toInstant(utc).toEpochMilliseconds()

    private suspend fun write(mark: SlotRowMark, millis: Long, sensor: Long) = useCase(mark, millis, sensor, utc)

    private fun sensors() = rows.values.map { it.stepSensor }

    @Test
    fun `같은 칸에서는 직전 slot행을 지금 값으로 바꾼다`() = runTest {
        val mark = SlotRowMark()
        write(mark, at(9, 1), 100)
        write(mark, at(9, 10), 110)
        write(mark, at(9, 29, 59), 120)

        assertEquals(mapOf(at(9, 29, 59) to 120L), rows.mapValues { it.value.stepSensor })
    }

    @Test
    fun `칸이 바뀌면 앞 칸의 slot행은 남는다`() = runTest {
        val mark = SlotRowMark()
        write(mark, at(9, 20), 100)
        write(mark, at(9, 31), 110)
        write(mark, at(9, 40), 120)

        assertEquals(listOf(at(9, 20), at(9, 40)), rows.keys.toList())
        assertEquals(listOf(100L, 120L), sensors())
    }

    @Test
    fun `끊은 뒤에는 고정행을 지우지 않는다`() = runTest {
        val mark = SlotRowMark()
        write(mark, at(9, 1), 100)
        mark.fix { rows[at(9, 5)] = StepData(at(9, 5), 105) }
        write(mark, at(9, 10), 110)
        write(mark, at(9, 20), 120)

        assertEquals(listOf(at(9, 1), at(9, 5), at(9, 20)), rows.keys.toList())
        assertEquals(105L, rows.getValue(at(9, 5)).stepSensor)
    }

    @Test
    fun `새 표식(새 프로세스)은 이전 프로세스의 slot행을 지우지 않는다`() = runTest {
        write(SlotRowMark(), at(9, 1), 74060)
        write(SlotRowMark(), at(9, 10), 100)

        assertEquals(listOf(74060L, 100L), sensors())
    }

    @Test
    fun `slot행을 쓰는 중에 고정행이 들어와도 그 뒤의 slot행은 끊긴다`() = runTest {
        val mark = SlotRowMark()
        write(mark, at(9, 1), 100)

        val gate = CompletableDeferred<Unit>()
        repository.gate = gate
        launch { write(mark, at(9, 9), 109) }
        runCurrent()
        launch { mark.fix { rows[at(9, 10)] = StepData(at(9, 10), 110) } }
        runCurrent()
        repository.gate = null
        gate.complete(Unit)
        advanceUntilIdle()

        write(mark, at(9, 12), 112)

        assertEquals(listOf(at(9, 9), at(9, 10), at(9, 12)), rows.keys.toList())
    }

    private class FakeRowRepository(private val rows: MutableMap<Long, StepData>) : StepRepository {
        var gate: CompletableDeferred<Unit>? = null

        override suspend fun insertStepSensor(stepData: StepData): Result<Unit> {
            gate?.await()
            rows[stepData.rawCreatedTime] = stepData
            return Result.success(Unit)
        }

        override suspend fun replaceStepRow(oldRawCreatedTime: Long, stepData: StepData): Result<Unit> {
            rows.remove(oldRawCreatedTime)
            return insertStepSensor(stepData)
        }

        override fun getAccelerateStep(): Flow<Int?> = TODO()
        override suspend fun updateAccelerateStep(newStep: Int): Result<Unit> = TODO()
        override suspend fun replaceStepSensors(startMillis: Long, endMillis: Long, stepDataList: List<StepData>): Result<Unit> = TODO()
        override suspend fun getLastStepDataSince(startMillis: Long): Result<StepData?> = TODO()
        override suspend fun getStepDataListByDate(date: String): Result<List<StepData>> = TODO()
        override fun getStepDataListByDateFlow(date: String): Flow<List<StepData>> = TODO()
        override fun getIsStepEnabledFlow(): Flow<Boolean> = TODO()
        override suspend fun updateIsStepEnabled(value: Boolean): Result<Unit> = TODO()
        override fun getStepDataListInRangeFlow(startMillis: Long, endMillis: Long): Flow<List<StepData>> = TODO()
    }
}
