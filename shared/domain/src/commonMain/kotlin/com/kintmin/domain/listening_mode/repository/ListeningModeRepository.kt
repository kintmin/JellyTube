package com.kintmin.domain.listening_mode.repository

import com.kintmin.domain.listening_mode.model.ListeningModeLayout
import com.kintmin.domain.listening_mode.model.ListeningModeSession
import kotlinx.coroutines.flow.Flow

interface ListeningModeRepository {
    suspend fun getPreviousProcessSession(): Result<ListeningModeSession?>
    suspend fun startSession(session: ListeningModeSession): Result<Unit>
    suspend fun clearSession(): Result<Unit>
    suspend fun clearPreviousProcessSession(): Result<Unit>

    fun getListeningModeLayoutFlow(): Flow<ListeningModeLayout>
    suspend fun updateListeningModeLayout(value: ListeningModeLayout): Result<Unit>
}
