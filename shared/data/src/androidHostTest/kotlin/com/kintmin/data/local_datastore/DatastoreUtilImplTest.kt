package com.kintmin.data.local_datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class DatastoreUtilImplTest {

    @Test
    fun `다른 키만 바뀐 스냅샷은 구독자에게 가지 않는다`() = runTest {
        val util = DatastoreUtilImpl(
            FakeDataStore(
                flowOf(
                    preferences(speed = 1.0f, other = 10L),
                    preferences(speed = 1.0f, other = 11L),
                    preferences(speed = 1.0f, other = 12L),
                ),
            ),
        )

        assertEquals(listOf(1.0f), util.getData(PreferencesKey.PlaybackSpeed).toList())
    }

    @Test
    fun `값이 바뀐 스냅샷은 구독자에게 간다`() = runTest {
        val util = DatastoreUtilImpl(
            FakeDataStore(
                flowOf(
                    preferences(speed = 1.0f),
                    preferences(speed = 1.5f),
                ),
            ),
        )

        assertEquals(listOf(1.0f, 1.5f), util.getData(PreferencesKey.PlaybackSpeed).toList())
    }

    @Test
    fun `키가 비어 있으면 null 을 한 번만 준다`() = runTest {
        val util = DatastoreUtilImpl(
            FakeDataStore(
                flowOf(
                    preferences(other = 10L),
                    preferences(other = 11L),
                ),
            ),
        )

        assertEquals(listOf(null), util.getData(PreferencesKey.PlaybackSpeed).toList())
    }

    private fun preferences(speed: Float? = null, other: Long? = null): Preferences {
        val preferences = mutablePreferencesOf()
        if (speed != null) preferences[PreferencesKey.PlaybackSpeed.key] = speed
        if (other != null) preferences[PreferencesKey.AppUpdateLastCheckMillis.key] = other
        return preferences
    }
}

private class FakeDataStore(override val data: Flow<Preferences>) : DataStore<Preferences> {
    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
        throw UnsupportedOperationException()
}
