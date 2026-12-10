package com.kintmin.domain.listening_mode.repository

import com.kintmin.domain.listening_mode.model.ListeningModeSession

interface ListeningModeSessionRepository {
    suspend fun getSession(): Result<ListeningModeSession?>
    suspend fun startSession(session: ListeningModeSession): Result<Unit>
    suspend fun clearSession(): Result<Unit>

    /** [session] 이 그대로 남아 있을 때만 지운다. 그 사이에 새로 남긴 표식은 그대로 둔다. */
    suspend fun clearSessionIfUnchanged(session: ListeningModeSession): Result<Unit>
}
