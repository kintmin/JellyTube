package com.kintmin.data.repository_impl

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.kintmin.data.local_datastore.DatastoreUtil
import com.kintmin.data.local_datastore.PreferencesKey
import com.kintmin.data.local_datastore.converter.toJson
import com.kintmin.data.local_datastore.converter.toListeningModeLayoutOrNull
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.listening_mode.model.ListeningModeLayout
import com.kintmin.domain.listening_mode.model.ListeningModeSession
import com.kintmin.domain.listening_mode.repository.ListeningModeRepository
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * 키들을 한 번의 edit 로 다룬다. 나눠 쓰면 그 사이에 지우기가 끼어 반만 남는다.
 * [processId] 는 프로세스마다 하나여야 해서 싱글턴으로만 묶는다.
 */
@OptIn(ExperimentalUuidApi::class)
class ListeningModeRepositoryImpl constructor(
    private val dataStore: DataStore<Preferences>,
    private val datastoreUtil: DatastoreUtil,
    private val processId: String = Uuid.random().toString(),
) : ListeningModeRepository {

    override suspend fun getPreviousProcessSession(): Result<ListeningModeSession?> = suspendRunCatching {
        dataStore.data.first().takeIf { it.isFromPreviousProcess() }?.toSession()
    }

    override suspend fun startSession(session: ListeningModeSession): Result<Unit> = suspendRunCatching {
        dataStore.edit { preferences ->
            preferences[PreferencesKey.ListeningModeSessionStartedAtMillis.key] = session.startedAtMillis
            preferences[PreferencesKey.ListeningModeSessionProcessId.key] = processId
            val bootId = session.bootId
            if (bootId == null) {
                preferences.remove(PreferencesKey.ListeningModeSessionBootId.key)
            } else {
                preferences[PreferencesKey.ListeningModeSessionBootId.key] = bootId
            }
        }
    }

    override suspend fun clearSession(): Result<Unit> = suspendRunCatching {
        dataStore.edit { it.removeSession() }
    }

    override suspend fun clearPreviousProcessSession(): Result<Unit> = suspendRunCatching {
        dataStore.edit { if (it.isFromPreviousProcess()) it.removeSession() }
    }

    private fun Preferences.isFromPreviousProcess(): Boolean =
        this[PreferencesKey.ListeningModeSessionProcessId.key] != processId

    private fun Preferences.toSession(): ListeningModeSession? {
        val startedAtMillis = this[PreferencesKey.ListeningModeSessionStartedAtMillis.key] ?: return null
        return ListeningModeSession(this[PreferencesKey.ListeningModeSessionBootId.key], startedAtMillis)
    }

    private fun MutablePreferences.removeSession() {
        remove(PreferencesKey.ListeningModeSessionStartedAtMillis.key)
        remove(PreferencesKey.ListeningModeSessionBootId.key)
        remove(PreferencesKey.ListeningModeSessionProcessId.key)
    }

    override fun getListeningModeLayoutFlow(): Flow<ListeningModeLayout> {
        return datastoreUtil.getData(PreferencesKey.ListeningModeLayout).map { json ->
            json?.toListeningModeLayoutOrNull() ?: ListeningModeLayout.DEFAULT
        }
    }

    override suspend fun updateListeningModeLayout(value: ListeningModeLayout): Result<Unit> {
        return datastoreUtil.updateData(PreferencesKey.ListeningModeLayout, value.toJson())
    }
}
