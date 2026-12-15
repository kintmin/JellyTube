package com.kintmin.domain.listening_mode.repository

import com.kintmin.domain.listening_mode.model.ListeningModeSession

interface ListeningModeSessionRepository {
    suspend fun getPreviousProcessSession(): Result<ListeningModeSession?>
    suspend fun startSession(session: ListeningModeSession): Result<Unit>
    suspend fun clearSession(): Result<Unit>
    suspend fun clearPreviousProcessSession(): Result<Unit>
}
