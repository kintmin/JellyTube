package com.kintmin.data.local_datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import com.kintmin.domain.common.suspendRunCatching
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okio.Path.Companion.toPath

class DatastoreUtilImpl(
    private val dataStore: DataStore<Preferences>,
): DatastoreUtil {

    override suspend fun <T> updateData(
        preferencesKey: PreferencesKey<T>,
        newData: T
    ): Result<Unit> {
        return withContext(Dispatchers.IO) {
            suspendRunCatching<Unit> {
                dataStore.edit { settings ->
                    settings[preferencesKey.key] = newData
                }
            }
        }
    }

    /**
     * `dataStore.data` 는 **어느 키가 쓰이든** 스냅샷 전체를 다시 방출한다. 거르지 않으면 걸음
     * 센서처럼 잦은 쓰기가 무관한 설정의 구독자까지 매번 깨운다.
     */
    override fun <T> getData(preferencesKey: PreferencesKey<T>): Flow<T?> {
        return dataStore.data.map {
            it[preferencesKey.key]
        }.distinctUntilChanged()
    }
}

internal const val DATASTORE_FILE_NAME = "settings.preferences_pb"

internal fun createPreferencesDataStore(
    producePath: () -> String,
): DataStore<Preferences> {
    return PreferenceDataStoreFactory.createWithPath(
        produceFile = { producePath().toPath() },
    )
}
