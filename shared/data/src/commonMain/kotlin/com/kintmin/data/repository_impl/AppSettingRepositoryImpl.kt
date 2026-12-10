package com.kintmin.data.repository_impl

import com.kintmin.data.local_datastore.DatastoreUtil
import com.kintmin.data.local_datastore.PreferencesKey
import com.kintmin.data.local_datastore.toListeningModeLayoutOrNull
import com.kintmin.data.local_datastore.toJson
import com.kintmin.domain.app_setting.model.ListeningModeLayout
import com.kintmin.domain.app_setting.model.PlaylistViewMode
import com.kintmin.domain.app_setting.repository.AppSettingRepository
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.listening_mode.model.ListeningModeSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class AppSettingRepositoryImpl constructor(
    private val datastoreUtil: DatastoreUtil,
) : AppSettingRepository {

    override fun getShouldInsertAtTopOnDownloadFlow(): Flow<Boolean> {
        return datastoreUtil.getData(PreferencesKey.ShouldInsertAtTopOnDownload).map {
            it ?: false
        }
    }

    override fun getPlaylistIdOnDownloadFlow(): Flow<Int?> {
        return datastoreUtil.getData(PreferencesKey.PlaylistIdOnDownload)
    }

    override suspend fun updateShouldInsertAtTopOnDownload(value: Boolean): Result<Unit> {
        return datastoreUtil.updateData(PreferencesKey.ShouldInsertAtTopOnDownload, value)
    }

    override suspend fun updatePlaylistIdOnDownload(playlistId: Int): Result<Unit> {
        return datastoreUtil.updateData(PreferencesKey.PlaylistIdOnDownload, playlistId)
    }

    override fun getIsStepEnabledFlow(): Flow<Boolean> {
        return datastoreUtil.getData(PreferencesKey.IsStepEnabled).map {
            it ?: false
        }
    }

    override suspend fun updateIsStepEnabled(value: Boolean): Result<Unit> {
        return datastoreUtil.updateData(PreferencesKey.IsStepEnabled, value)
    }

    override fun getPlaylistViewModeFlow(): Flow<PlaylistViewMode> {
        return datastoreUtil.getData(PreferencesKey.PlaylistViewMode).map { name ->
            // 저장된 이름이 없거나 더 이상 없는 값이면 기본으로 떨어진다.
            PlaylistViewMode.entries.firstOrNull { it.name == name } ?: PlaylistViewMode.DEFAULT
        }
    }

    override suspend fun updatePlaylistViewMode(value: PlaylistViewMode): Result<Unit> {
        return datastoreUtil.updateData(PreferencesKey.PlaylistViewMode, value.name)
    }

    override fun getListeningModeLayoutFlow(): Flow<ListeningModeLayout> {
        return datastoreUtil.getData(PreferencesKey.ListeningModeLayout).map { json ->
            json?.toListeningModeLayoutOrNull() ?: ListeningModeLayout.DEFAULT
        }
    }

    override suspend fun updateListeningModeLayout(value: ListeningModeLayout): Result<Unit> {
        return datastoreUtil.updateData(PreferencesKey.ListeningModeLayout, value.toJson())
    }

    override fun getHasShownNotificationNoticeFlow(): Flow<Boolean> {
        return datastoreUtil.getData(PreferencesKey.HasShownNotificationNotice).map { it ?: false }
    }

    override suspend fun markNotificationNoticeShown(): Result<Unit> {
        return datastoreUtil.updateData(PreferencesKey.HasShownNotificationNotice, true)
    }

    override fun getHasShownBackupNoticeFlow(): Flow<Boolean> {
        return datastoreUtil.getData(PreferencesKey.HasShownBackupNotice).map { it ?: false }
    }

    override suspend fun markBackupNoticeShown(): Result<Unit> {
        return datastoreUtil.updateData(PreferencesKey.HasShownBackupNotice, true)
    }

    override suspend fun resetBackupNoticeShown(): Result<Unit> {
        return datastoreUtil.updateData(PreferencesKey.HasShownBackupNotice, false)
    }

    override suspend fun getListeningModeSession(): Result<ListeningModeSession?> = suspendRunCatching {
        val startedAtMillis = datastoreUtil.getData(PreferencesKey.ListeningModeSessionStartedAtMillis).first()
            ?: return@suspendRunCatching null
        ListeningModeSession(
            bootId = datastoreUtil.getData(PreferencesKey.ListeningModeSessionBootId).first(),
            startedAtMillis = startedAtMillis,
        )
    }

    override suspend fun startListeningModeSession(session: ListeningModeSession): Result<Unit> = suspendRunCatching {
        val bootId = session.bootId
        if (bootId == null) {
            datastoreUtil.removeData(PreferencesKey.ListeningModeSessionBootId).getOrThrow()
        } else {
            datastoreUtil.updateData(PreferencesKey.ListeningModeSessionBootId, bootId).getOrThrow()
        }
        datastoreUtil.updateData(PreferencesKey.ListeningModeSessionStartedAtMillis, session.startedAtMillis).getOrThrow()
    }

    override suspend fun clearListeningModeSession(): Result<Unit> {
        return datastoreUtil.removeData(PreferencesKey.ListeningModeSessionStartedAtMillis)
    }
}
