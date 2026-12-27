package com.kintmin.domain.ear_training.usecase

import com.kintmin.domain.ear_training.model.Badge
import com.kintmin.domain.ear_training.repository.EarnedBadgeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** 그 시각부터 받은 뱃지. 한 업적의 여러 단계를 한꺼번에 받았으면 가장 높은 단계만 준다. */
class FetchNewBadgesFlowUseCase constructor(
    private val earnedBadgeRepository: EarnedBadgeRepository,
) {
    operator fun invoke(sinceMillis: Long): Flow<List<Badge>> = earnedBadgeRepository.getEarnedBadgeListFlow().map { earned ->
        earned.filter { it.earnedAtMillis >= sinceMillis }
            .map { it.badge }
            .groupBy { it.achievement }
            .map { (_, badges) -> badges.maxBy { it.level } }
    }
}
