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
                    preferences(speed = 1.0f, sensor = 10L),
                    preferences(speed = 1.0f, sensor = 11L),
                    preferences(speed = 1.0f, sensor = 12L),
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
                    preferences(sensor = 10L),
                    preferences(sensor = 11L),
                ),
            ),
        )

        assertEquals(listOf(null), util.getData(PreferencesKey.PlaybackSpeed).toList())
    }

    private fun preferences(speed: Float? = null, sensor: Long? = null): Preferences {
        val preferences = mutablePreferencesOf()
        if (speed != null) preferences[PreferencesKey.PlaybackSpeed.key] = speed
        if (sensor != null) preferences[PreferencesKey.LastStepSensor.key] = sensor
        return preferences
    }
}

private class FakeDataStore(override val data: Flow<Preferences>) : DataStore<Preferences> {
    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
        throw UnsupportedOperationException()
}
