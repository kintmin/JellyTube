package com.kintmin.domain.ear_training.usecase

import com.kintmin.domain.ear_training.model.EarnedBadge
import com.kintmin.domain.ear_training.repository.EarnedBadgeRepository
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.ErrorLog
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

/** 조건을 채운 뱃지를 남긴다. 기록이 느는 것을 지켜보며 취소할 때까지 끝나지 않는다. */
class AwardBadgesUseCase constructor(
    private val fetchAchievementStatusFlowUseCase: FetchAchievementStatusFlowUseCase,
    private val earnedBadgeRepository: EarnedBadgeRepository,
    private val appLog: AppLog,
) {
    suspend operator fun invoke() {
        fetchAchievementStatusFlowUseCase().map { it.unawardedBadges }.collect { badges ->
            if (badges.isEmpty()) return@collect
            val earnedAtMillis = Clock.System.now().toEpochMilliseconds()
            earnedBadgeRepository.insertAll(badges.map { EarnedBadge(it, earnedAtMillis) })
                .onFailure { appLog.sendErrorLog(ErrorLog(LogTag.EAR_TRAINING, "이룬 뱃지를 남기지 못함: $badges", it)) }
        }
    }
}
