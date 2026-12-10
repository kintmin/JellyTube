package com.kintmin.domain.app_setting.repository

import com.kintmin.domain.app_setting.model.ListeningModeLayout
import com.kintmin.domain.app_setting.model.PlaylistViewMode
import com.kintmin.domain.listening_mode.model.ListeningModeSession
import kotlinx.coroutines.flow.Flow

interface AppSettingRepository {
    fun getShouldInsertAtTopOnDownloadFlow(): Flow<Boolean>
    // 다운로드 대상 플레이리스트 id. 미설정 시 null(소비 측에서 미분류로 해석).
    fun getPlaylistIdOnDownloadFlow(): Flow<Int?>
    fun getIsStepEnabledFlow(): Flow<Boolean>
    suspend fun updateShouldInsertAtTopOnDownload(value: Boolean): Result<Unit>
    suspend fun updatePlaylistIdOnDownload(playlistId: Int): Result<Unit>
    suspend fun updateIsStepEnabled(value: Boolean): Result<Unit>
    fun getPlaylistViewModeFlow(): Flow<PlaylistViewMode>
    suspend fun updatePlaylistViewMode(value: PlaylistViewMode): Result<Unit>
    fun getListeningModeLayoutFlow(): Flow<ListeningModeLayout>
    suspend fun updateListeningModeLayout(value: ListeningModeLayout): Result<Unit>

    /** 첫 화면 안내는 사용자가 답하면 다시 띄우지 않는다. 백업 안내만 폴더에 접근할 수 없게 되면 되살린다. */
    fun getHasShownNotificationNoticeFlow(): Flow<Boolean>
    suspend fun markNotificationNoticeShown(): Result<Unit>
    fun getHasShownBackupNoticeFlow(): Flow<Boolean>
    suspend fun markBackupNoticeShown(): Result<Unit>
    suspend fun resetBackupNoticeShown(): Result<Unit>

    suspend fun getListeningModeSession(): Result<ListeningModeSession?>
    suspend fun startListeningModeSession(session: ListeningModeSession): Result<Unit>
    suspend fun clearListeningModeSession(): Result<Unit>
}
