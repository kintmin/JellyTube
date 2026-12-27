package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.Achievement
import com.kintmin.domain.ear_training.model.AnsweredSession
import com.kintmin.domain.ear_training.model.ArcadeGame
import com.kintmin.domain.ear_training.model.Badge
import com.kintmin.domain.ear_training.model.BadgeGoal
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.PracticeStreak

/** 모든 뱃지까지 온 만큼. */
internal fun badgeGoalsOf(
    sessions: List<AnsweredSession>,
    longestArcadeHitStreak: Int,
    practiceStreak: PracticeStreak,
    solvedPairCount: Int,
    passedLessons: Set<EarLesson>,
): List<BadgeGoal> {
    val bests = arcadeBestsOf(sessions)
    val correctCount = sessions.sumOf { it.correctCount }
    return Achievement.entries.flatMap { achievement ->
        when (achievement) {
            Achievement.ARCADE_DEPTH -> achievement.countGoals { bests[null] ?: 0 }
            Achievement.ARCADE_HIT_STREAK -> achievement.countGoals { longestArcadeHitStreak }
            Achievement.EVERY_GAME_DEPTH -> achievement.countGoals { ArcadeGame.entries.minOf { bests[it] ?: 0 } }
            // 끊겼어도 전에 이어 온 날로 이룬 것은 이룬 것이고, 다음 것은 지금 이어지는 날로 다시 쌓는다.
            Achievement.PRACTICE_STREAK -> achievement.countGoals { level ->
                if (practiceStreak.longestDays >= level) practiceStreak.longestDays else practiceStreak.days
            }
            Achievement.CORRECT_ANSWERS -> achievement.countGoals { correctCount }
            Achievement.SOLVED_PAIRS -> achievement.countGoals { solvedPairCount }
            Achievement.INTERVAL_EAR,
            Achievement.CHORD_EAR,
            Achievement.DEGREE_EAR,
            Achievement.HARMONY_EAR,
            Achievement.RHYTHM_EAR,
            Achievement.MELODY_EAR,
            -> achievement.lessonGoals(passedLessons)
        }
    }
}

private fun Achievement.countGoals(countFor: (level: Int) -> Int): List<BadgeGoal> =
    levels.map { BadgeGoal(Badge(this, it), current = countFor(it), target = it) }

/** 앞 단계의 과까지 모두 통과해야 그 단계의 뱃지를 받는다. */
private fun Achievement.lessonGoals(passedLessons: Set<EarLesson>): List<BadgeGoal> = levels.map { stage ->
    val lessons = EarLesson.entries.filter { it.track == track && it.stage <= stage }
    BadgeGoal(Badge(this, stage), current = lessons.count { it in passedLessons }, target = lessons.size)
}
