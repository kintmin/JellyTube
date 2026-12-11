package com.kintmin.data.local_datastore

import kotlinx.coroutines.flow.Flow

interface DatastoreUtil {

    suspend fun <T> updateData(preferencesKey: PreferencesKey<T>, newData: T): Result<Unit>
    /** 한 번의 쓰기로 모두 반영한다. 값이 null 인 키는 지운다. */
    suspend fun updateData(vararg entries: PreferencesEntry<*>): Result<Unit>
    fun <T> getData(preferencesKey: PreferencesKey<T>): Flow<T?>
}