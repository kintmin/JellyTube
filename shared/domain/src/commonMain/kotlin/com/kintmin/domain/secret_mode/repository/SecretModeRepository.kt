package com.kintmin.domain.secret_mode.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface SecretModeRepository {
    val isEnabledFlow: StateFlow<Boolean>
    suspend fun setEnabled(value: Boolean)

    fun getMinutesFlow(): Flow<Int>
    suspend fun updateMinutes(minutes: Int): Result<Unit>

    companion object {
        const val DEFAULT_MINUTES = 30
    }
}
