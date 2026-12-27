package com.kintmin.data.repository_impl

import com.kintmin.data.local_db.dao.EarTrainingRecordDao
import com.kintmin.data.local_db.model.EarnedBadgeEntity
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.ear_training.model.Achievement
import com.kintmin.domain.ear_training.model.Badge
import com.kintmin.domain.ear_training.model.EarnedBadge
import com.kintmin.domain.ear_training.repository.EarnedBadgeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

internal class EarnedBadgeRepositoryImpl(
    private val earTrainingRecordDao: EarTrainingRecordDao,
) : EarnedBadgeRepository {

    override suspend fun insertAll(badges: List<EarnedBadge>): Result<Unit> = withContext(Dispatchers.IO) {
        suspendRunCatching {
            earTrainingRecordDao.insertNewEarnedBadges(
                badges.map { EarnedBadgeEntity(it.badge.achievement.name, it.badge.level, it.earnedAtMillis) }
            )
        }
    }

    override fun getEarnedBadgeListFlow(): Flow<List<EarnedBadge>> = earTrainingRecordDao.getEarnedBadgeListFlow()
        .map { entities -> entities.mapNotNull { it.toDomainOrNull() } }
        .flowOn(Dispatchers.IO)
}

/** 새 버전에서 만든 백업을 되돌리면 이 버전이 모르는 이름이 들어 있을 수 있다. */
private fun EarnedBadgeEntity.toDomainOrNull(): EarnedBadge? {
    val achievement = Achievement.entries.find { it.name == achievement } ?: return null
    return EarnedBadge(Badge(achievement, level), earnedAt)
}
