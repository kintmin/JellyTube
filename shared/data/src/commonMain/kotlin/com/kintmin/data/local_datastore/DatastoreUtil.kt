package com.kintmin.data.local_datastore

import androidx.datastore.preferences.core.MutablePreferences
import kotlinx.coroutines.flow.Flow

interface DatastoreUtil {

    suspend fun <T> updateData(preferencesKey: PreferencesKey<T>, newData: T): Result<Unit>
    /** [transform] 의 변경을 한 번의 쓰기로 반영한다. */
    suspend fun edit(transform: (MutablePreferences) -> Unit): Result<Unit>
    fun <T> getData(preferencesKey: PreferencesKey<T>): Flow<T?>
}