package com.kintmin.domain.ear_training.model

import org.junit.Assert.assertEquals
import org.junit.Test

class AchievementStatusTest {

    @Test
    fun `내세울 뱃지는 업적마다 가장 높은 단계 하나이고, 높은 단계와 나중에 받은 것이 앞선다`() {
        val depths = Achievement.ARCADE_DEPTH.levels.map { Badge(Achievement.ARCADE_DEPTH, it) }
        val streak = Badge(Achievement.PRACTICE_STREAK, Achievement.PRACTICE_STREAK.levels[0])
        val answers = Badge(Achievement.CORRECT_ANSWERS, Achievement.CORRECT_ANSWERS.levels[0])
        val status = AchievementStatus(
            streak = PracticeStreak(days = 0, longestDays = 0, isTodayDone = false),
            correctCount = 0,
            goals = emptyList(),
            earnedBadges = listOf(
                EarnedBadge(depths[1], earnedAtMillis = 1),
                EarnedBadge(depths[0], earnedAtMillis = 1),
                EarnedBadge(streak, earnedAtMillis = 2),
                EarnedBadge(answers, earnedAtMillis = 3),
            ),
        )

        assertEquals(listOf(depths[1], answers, streak), status.bestBadges)
    }
}
