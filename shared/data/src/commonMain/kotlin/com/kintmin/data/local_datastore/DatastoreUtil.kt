package com.kintmin.data.local_datastore

import kotlinx.coroutines.flow.Flow

interface DatastoreUtil {

    suspend fun <T> updateData(preferencesKey: PreferencesKey<T>, newData: T): Result<Unit>
    /** [entries] 를 한 번의 쓰기로 남긴다. */
    suspend fun updateData(vararg entries: PreferencesEntry<*>): Result<Unit>
    fun <T> getData(preferencesKey: PreferencesKey<T>): Flow<T?>
}