package com.kintmin.domain.ear_training.repository

import com.kintmin.domain.ear_training.model.EarnedBadge
import kotlinx.coroutines.flow.Flow

interface EarnedBadgeRepository {
    suspend fun insertAll(badges: List<EarnedBadge>): Result<Unit>
    fun getEarnedBadgeListFlow(): Flow<List<EarnedBadge>>
}
