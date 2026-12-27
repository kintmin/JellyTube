package com.kintmin.domain.ear_training.usecase

import com.kintmin.domain.common.todayLocalDate
import com.kintmin.domain.ear_training.model.AchievementStatus
import com.kintmin.domain.ear_training.model.EarTrainingMode
import com.kintmin.domain.ear_training.repository.AnsweredQuestionRepository
import com.kintmin.domain.ear_training.repository.EarnedBadgeRepository
import com.kintmin.domain.ear_training.repository.PassedTrainingRepository
import com.kintmin.domain.ear_training.rule.badgeGoalsOf
import com.kintmin.domain.ear_training.rule.lessonProgressesOf
import com.kintmin.domain.ear_training.rule.practiceStreakOf
import com.kintmin.domain.ear_training.rule.solvedPairCountOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.datetime.TimeZone

/** 답한 기록과 기준을 넘긴 기록에서 셈한 업적. */
class FetchAchievementStatusFlowUseCase constructor(
    private val answeredQuestionRepository: AnsweredQuestionRepository,
    private val passedTrainingRepository: PassedTrainingRepository,
    private val earnedBadgeRepository: EarnedBadgeRepository,
) {
    operator fun invoke(): Flow<AchievementStatus> = combine(
        answeredQuestionRepository.getAnsweredSessionListFlow(),
        answeredQuestionRepository.getLongestHitStreakFlow(setOf(EarTrainingMode.ARCADE_MIX, EarTrainingMode.ARCADE_GAME)),
        answeredQuestionRepository.getWrongAnswerListFlow(),
        passedTrainingRepository.getPassedTrainingListFlow(),
        earnedBadgeRepository.getEarnedBadgeListFlow(),
    ) { sessions, longestArcadeHitStreak, wrongAnswers, passedTrainings, earnedBadges ->
        val timeZone = TimeZone.currentSystemDefault()
        val today = todayLocalDate(timeZone)
        val streak = practiceStreakOf(sessions, today, timeZone)
        val passedLessons = lessonProgressesOf(passedTrainings, today, timeZone).keys
        AchievementStatus(
            streak = streak,
            correctCount = sessions.sumOf { it.correctCount },
            passedLessonCount = passedLessons.size,
            goals = badgeGoalsOf(
                sessions = sessions,
                longestArcadeHitStreak = longestArcadeHitStreak,
                practiceStreak = streak,
                solvedPairCount = solvedPairCountOf(wrongAnswers, passedTrainings, timeZone),
                passedLessons = passedLessons,
            ),
            earnedBadges = earnedBadges,
        )
    }.flowOn(Dispatchers.Default)
}
