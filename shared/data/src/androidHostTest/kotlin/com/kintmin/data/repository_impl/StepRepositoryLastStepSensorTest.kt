package com.kintmin.data.repository_impl

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.kintmin.data.local_datastore.DatastoreUtilImpl
import com.kintmin.domain.step.model.LastStepSensor
import com.kintmin.data.local_db.dao.StepDao
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StepRepositoryLastStepSensorTest {

    private val dataStore = InMemoryDataStore()
    private val stepDao = mockk<StepDao>(relaxed = true)
    private val repository = StepRepositoryImpl(stepDao, DatastoreUtilImpl(dataStore))

    @Test
    fun `다른 기기 데이터를 지우면 기록과 마지막 센서 값을 지우고 식별자를 바꾼다`() = runTest {
        repository.updateStepDeviceId("other")
        repository.updateLastStepSensorAt(74060L, "20261209", 1_000L, "A")

        assertTrue(repository.clearStepDataForDevice("this").isSuccess)

        coVerify(exactly = 1) { stepDao.deleteAll() }
        assertNull(repository.getLastStepSensorForToday("20261209").first())
        assertEquals("this", repository.getStepDeviceId().first())
    }

    @Test
    fun `정리 중에 취소되면 실패로 바꾸지 않고 취소를 올린다`() = runTest {
        coEvery { stepDao.deleteAll() } throws CancellationException()

        val thrown = runCatching { repository.clearStepDataForDevice("this") }.exceptionOrNull()

        assertTrue(thrown is CancellationException)
    }

    @Test
    fun `한 번의 쓰기 사이의 섞인 조합을 내보내지 않는다`() = runTest {
        repository.updateLastStepSensorAt(1L, "20261209", 1_000L, "A")
        val seen = mutableListOf<LastStepSensor?>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            repository.getLastStepSensorForToday("20261209").toList(seen)
        }

        repository.updateLastStepSensorAt(2L, "20261209", 2_000L, "B")
        job.cancel()

        assertEquals(listOf(LastStepSensor(1L, 1_000L, "A"), LastStepSensor(2L, 2_000L, "B")), seen)
    }

    @Test
    fun `기록을 지우지 못하면 식별자를 바꾸지 않는다`() = runTest {
        repository.updateStepDeviceId("other")
        coEvery { stepDao.deleteAll() } throws IllegalStateException()

        assertTrue(repository.clearStepDataForDevice("this").isFailure)

        assertEquals("other", repository.getStepDeviceId().first())
    }

    @Test
    fun `네 값을 한 번의 쓰기로 남기고 같은 값으로 읽는다`() = runTest {
        repository.updateLastStepSensorAt(74060L, "20261209", 1_000L, "A")

        assertEquals(1, dataStore.writeCount)
        assertEquals(LastStepSensor(74060L, 1_000L, "A"), repository.getLastStepSensorForToday("20261209").first())
    }

    @Test
    fun `부팅 식별자가 null 이면 이전 부팅 식별자를 지운다`() = runTest {
        repository.updateLastStepSensorAt(74060L, "20261209", 1_000L, "A")
        repository.updateLastStepSensorAt(5L, "20261209", 2_000L, null)

        assertEquals(LastStepSensor(5L, 2_000L, null), repository.getLastStepSensorForToday("20261209").first())
    }

    @Test
    fun `저장된 날짜가 오늘이 아니면 null 이다`() = runTest {
        repository.updateLastStepSensorAt(74060L, "20261209", 1_000L, "A")

        assertNull(repository.getLastStepSensorForToday("20261210").first())
    }

    @Test
    fun `센서 값만 쓴 이전 버전의 값은 칸과 부팅 횟수 없이 읽는다`() = runTest {
        repository.updateLastStepSensor(74060L)
        repository.updateLastStepSensorDate("20261209")

        assertEquals(LastStepSensor(74060L, null, null), repository.getLastStepSensorForToday("20261209").first())
    }
}

private class InMemoryDataStore : DataStore<Preferences> {
    private val state = MutableStateFlow(emptyPreferences())
    var writeCount = 0
        private set

    override val data: Flow<Preferences> = state

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
        writeCount++
        return transform(state.value).also { state.value = it }
    }
}
