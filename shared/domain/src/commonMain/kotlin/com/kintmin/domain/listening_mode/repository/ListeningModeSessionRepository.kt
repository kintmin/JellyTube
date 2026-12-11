package com.kintmin.domain.listening_mode.repository

import com.kintmin.domain.listening_mode.model.ListeningModeSession

/** 표식은 남긴 프로세스를 기억한다. 이번 프로세스가 남긴 표식은 지난 실행의 것으로 다루지 않는다. */
interface ListeningModeSessionRepository {
    suspend fun getPreviousProcessSession(): Result<ListeningModeSession?>
    suspend fun startSession(session: ListeningModeSession): Result<Unit>
    suspend fun clearSession(): Result<Unit>
    suspend fun clearPreviousProcessSession(): Result<Unit>
}
