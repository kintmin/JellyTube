package com.kintmin.data.repository_impl

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.kintmin.data.local_datastore.PreferencesKey
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.listening_mode.model.ListeningModeSession
import com.kintmin.domain.listening_mode.repository.ListeningModeSessionRepository
import kotlinx.coroutines.flow.first

/** 두 키를 한 번의 edit 로 다룬다. 나눠 쓰면 그 사이에 지우기가 끼어 반만 남는다. */
class ListeningModeSessionRepositoryImpl constructor(
    private val dataStore: DataStore<Preferences>,
) : ListeningModeSessionRepository {

    override suspend fun getSession(): Result<ListeningModeSession?> = suspendRunCatching {
        dataStore.data.first().toSession()
    }

    override suspend fun startSession(session: ListeningModeSession): Result<Unit> = suspendRunCatching {
        dataStore.edit { preferences ->
            preferences[PreferencesKey.ListeningModeSessionStartedAtMillis.key] = session.startedAtMillis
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

    override suspend fun clearSessionIfUnchanged(session: ListeningModeSession): Result<Unit> = suspendRunCatching {
        dataStore.edit { if (it.toSession() == session) it.removeSession() }
    }

    private fun Preferences.toSession(): ListeningModeSession? {
        val startedAtMillis = this[PreferencesKey.ListeningModeSessionStartedAtMillis.key] ?: return null
        return ListeningModeSession(this[PreferencesKey.ListeningModeSessionBootId.key], startedAtMillis)
    }

    private fun MutablePreferences.removeSession() {
        remove(PreferencesKey.ListeningModeSessionStartedAtMillis.key)
        remove(PreferencesKey.ListeningModeSessionBootId.key)
    }
}
