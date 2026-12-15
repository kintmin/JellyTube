package com.kintmin.domain.app_setting.repository

import com.kintmin.domain.app_setting.model.ListeningModeLayout
import com.kintmin.domain.app_setting.model.PlaylistViewMode
import kotlinx.coroutines.flow.Flow

interface AppSettingRepository {
    fun getShouldInsertAtTopOnDownloadFlow(): Flow<Boolean>
    fun getPlaylistIdOnDownloadFlow(): Flow<Int?>
    fun getIsStepEnabledFlow(): Flow<Boolean>
    suspend fun updateShouldInsertAtTopOnDownload(value: Boolean): Result<Unit>
    suspend fun updatePlaylistIdOnDownload(playlistId: Int): Result<Unit>
    suspend fun updateIsStepEnabled(value: Boolean): Result<Unit>
    fun getPlaylistViewModeFlow(): Flow<PlaylistViewMode>
    suspend fun updatePlaylistViewMode(value: PlaylistViewMode): Result<Unit>
    fun getListeningModeLayoutFlow(): Flow<ListeningModeLayout>
    suspend fun updateListeningModeLayout(value: ListeningModeLayout): Result<Unit>

    fun getHasShownNotificationNoticeFlow(): Flow<Boolean>
    suspend fun markNotificationNoticeShown(): Result<Unit>
    fun getHasShownBackupNoticeFlow(): Flow<Boolean>
    suspend fun markBackupNoticeShown(): Result<Unit>
    suspend fun resetBackupNoticeShown(): Result<Unit>
}
