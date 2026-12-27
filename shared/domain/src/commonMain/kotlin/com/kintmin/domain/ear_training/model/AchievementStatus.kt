package com.kintmin.domain.ear_training.model

/** 지금까지 해낸 것. [goals] 에는 모든 뱃지가 있고, [earnedBadges] 에는 지금은 조건에 못 미치는 것도 있다. */
data class AchievementStatus(
    val streak: PracticeStreak,
    val correctCount: Int,
    val goals: List<BadgeGoal>,
    val earnedBadges: List<EarnedBadge>,
) {
    /** 조건을 채웠는데 아직 받지 않은 뱃지. */
    val unawardedBadges: List<Badge>
        get() = goals.filter { it.isReached }.map { it.badge } - earnedBadges.map { it.badge }.toSet()

    /** 업적마다 가장 높은 뱃지 하나씩. 높은 단계가 앞이고, 단계가 같으면 나중에 받은 것이 앞이다. */
    val bestBadges: List<Badge>
        get() = earnedBadges
            .groupBy { it.badge.achievement }
            .map { (_, badges) -> badges.maxBy { it.badge.level } }
            .sortedByDescending { it.earnedAtMillis }
            .map { it.badge }
            .sortedByDescending { it.achievement.levels.indexOf(it.level) }

    fun earnedLevelsOf(achievement: Achievement): Set<Int> =
        earnedBadges.filter { it.badge.achievement == achievement }.map { it.badge.level }.toSet()

    /** 아직 받지 않은 것 가운데 가장 가까운 뱃지. 모두 받았으면 null 이다. */
    fun nextGoalOf(achievement: Achievement): BadgeGoal? {
        val earnedLevels = earnedLevelsOf(achievement)
        return goals.filter { it.badge.achievement == achievement && it.badge.level !in earnedLevels }.minByOrNull { it.badge.level }
    }
}
