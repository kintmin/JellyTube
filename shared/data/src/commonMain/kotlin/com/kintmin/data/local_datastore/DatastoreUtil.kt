package com.kintmin.data.local_datastore

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.flow.Flow

interface DatastoreUtil {

    suspend fun <T> updateData(preferencesKey: PreferencesKey<T>, newData: T): Result<Unit>
    /** [transform] 의 변경을 한 번의 쓰기로 반영한다. */
    suspend fun edit(transform: (MutablePreferences) -> Unit): Result<Unit>
    fun <T> getData(preferencesKey: PreferencesKey<T>): Flow<T?>
    /** 여러 키를 같은 시점의 값으로 읽는다. 키마다 따로 구독해 합치면 한 번의 쓰기 사이의 섞인 조합이 내려온다. */
    fun <R> getSnapshot(read: (Preferences) -> R): Flow<R>
}