package com.kintmin.data.repository_impl

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.kintmin.domain.listening_mode.model.ListeningModeSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ListeningModeSessionRepositoryImplTest {

    private val repository = ListeningModeSessionRepositoryImpl(InMemoryDataStore())

    private val session = ListeningModeSession(bootId = "12", startedAtMillis = 1_000L)

    @Test
    fun `남긴 표식을 그대로 읽는다`() = runTest {
        repository.startSession(session)

        assertEquals(session, repository.getSession().getOrThrow())
    }

    @Test
    fun `부팅 식별자 없이 다시 남기면 앞 표식의 식별자가 남지 않는다`() = runTest {
        repository.startSession(session)
        repository.startSession(ListeningModeSession(bootId = null, startedAtMillis = 2_000L))

        assertEquals(ListeningModeSession(bootId = null, startedAtMillis = 2_000L), repository.getSession().getOrThrow())
    }

    @Test
    fun `지우면 표식이 없다`() = runTest {
        repository.startSession(session)
        repository.clearSession()

        assertNull(repository.getSession().getOrThrow())
    }

    @Test
    fun `읽은 표식이 그대로면 지운다`() = runTest {
        repository.startSession(session)
        repository.clearSessionIfUnchanged(session)

        assertNull(repository.getSession().getOrThrow())
    }

    @Test
    fun `그 사이에 새로 남긴 표식은 지우지 않는다`() = runTest {
        val renewed = ListeningModeSession(bootId = "12", startedAtMillis = 2_000L)
        repository.startSession(session)
        repository.startSession(renewed)
        repository.clearSessionIfUnchanged(session)

        assertEquals(renewed, repository.getSession().getOrThrow())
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
