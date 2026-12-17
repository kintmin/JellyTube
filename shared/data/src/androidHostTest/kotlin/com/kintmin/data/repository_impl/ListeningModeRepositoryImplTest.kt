package com.kintmin.data.repository_impl

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.kintmin.data.local_datastore.DatastoreUtilImpl
import com.kintmin.domain.listening_mode.model.ListeningModeSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ListeningModeRepositoryImplTest {

    private val dataStore = InMemoryDataStore()
    private val previousProcess = ListeningModeRepositoryImpl(dataStore, DatastoreUtilImpl(dataStore), processId = "previous")
    private val currentProcess = ListeningModeRepositoryImpl(dataStore, DatastoreUtilImpl(dataStore), processId = "current")

    private val session = ListeningModeSession(bootId = "12", startedAtMillis = 1_000L)

    @Test
    fun `지난 프로세스가 남긴 표식을 그대로 읽는다`() = runTest {
        previousProcess.startSession(session)

        assertEquals(session, currentProcess.getPreviousProcessSession().getOrThrow())
    }

    @Test
    fun `이번 프로세스가 남긴 표식은 지난 실행의 것으로 읽지 않는다`() = runTest {
        currentProcess.startSession(session)

        assertNull(currentProcess.getPreviousProcessSession().getOrThrow())
    }

    @Test
    fun `부팅 식별자 없이 다시 남기면 앞 표식의 식별자가 남지 않는다`() = runTest {
        previousProcess.startSession(session)
        previousProcess.startSession(ListeningModeSession(bootId = null, startedAtMillis = 2_000L))

        assertEquals(
            ListeningModeSession(bootId = null, startedAtMillis = 2_000L),
            currentProcess.getPreviousProcessSession().getOrThrow(),
        )
    }

    @Test
    fun `지우면 표식이 없다`() = runTest {
        previousProcess.startSession(session)
        previousProcess.clearSession()

        assertNull(currentProcess.getPreviousProcessSession().getOrThrow())
    }

    @Test
    fun `지난 프로세스의 표식은 지운다`() = runTest {
        previousProcess.startSession(session)
        currentProcess.clearPreviousProcessSession()

        assertNull(ListeningModeRepositoryImpl(dataStore, DatastoreUtilImpl(dataStore), processId = "next").getPreviousProcessSession().getOrThrow())
    }

    @Test
    fun `그 사이에 이번 프로세스가 새로 남긴 표식은 지우지 않는다`() = runTest {
        val renewed = ListeningModeSession(bootId = "12", startedAtMillis = 2_000L)
        previousProcess.startSession(session)
        currentProcess.startSession(renewed)
        currentProcess.clearPreviousProcessSession()

        assertEquals(renewed, ListeningModeRepositoryImpl(dataStore, DatastoreUtilImpl(dataStore), processId = "next").getPreviousProcessSession().getOrThrow())
    }

    // 파일 DataStore 는 Windows 에서 임시 파일 이름 바꾸기가 실패해 쓰기가 들쭉날쭉하다.
    private class InMemoryDataStore : DataStore<Preferences> {
        private val state = MutableStateFlow(emptyPreferences())
        private val mutex = Mutex()

        override val data: Flow<Preferences> = state

        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
            mutex.withLock { transform(state.value).also { state.value = it } }
    }
}
