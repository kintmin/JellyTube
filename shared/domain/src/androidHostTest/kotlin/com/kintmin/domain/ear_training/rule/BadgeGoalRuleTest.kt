package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.Achievement
import com.kintmin.domain.ear_training.model.AnsweredSession
import com.kintmin.domain.ear_training.model.ArcadeGame
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarTrainingMode
import com.kintmin.domain.ear_training.model.EarTrainingMode.ARCADE_GAME
import com.kintmin.domain.ear_training.model.EarTrainingMode.ARCADE_MIX
import com.kintmin.domain.ear_training.model.PracticeStreak
import org.junit.Assert.assertEquals
import org.junit.Test

class BadgeGoalRuleTest {

    private fun session(mode: EarTrainingMode, lesson: EarLesson, correctCount: Int) =
        AnsweredSession(startedAtMillis = 0, mode, lesson, questionCount = correctCount, correctCount)

    /** 기록으로 [achievement] 의 뱃지 가운데 어느 단계까지 이뤘는지. */
    private fun reachedLevels(
        achievement: Achievement,
        sessions: List<AnsweredSession> = emptyList(),
        streak: PracticeStreak = PracticeStreak(days = 0, longestDays = 0, isTodayDone = false),
        passedLessons: Set<EarLesson> = emptySet(),
    ): List<Int> = goals(achievement, sessions, streak, passedLessons).filter { it.isReached }.map { it.badge.level }

    private fun goals(
        achievement: Achievement,
        sessions: List<AnsweredSession> = emptyList(),
        streak: PracticeStreak = PracticeStreak(days = 0, longestDays = 0, isTodayDone = false),
        passedLessons: Set<EarLesson> = emptySet(),
    ) = badgeGoalsOf(sessions, longestArcadeHitStreak = 0, streak, solvedPairCount = 0, passedLessons)
        .filter { it.badge.achievement == achievement }

    @Test
    fun `아무것도 하지 않았으면 이룬 뱃지가 없다`() {
        assertEquals(emptyList<Int>(), Achievement.entries.flatMap { reachedLevels(it) })
    }

    @Test
    fun `내려간 수심의 뱃지는 섞어서 한 판에서만 받는다`() {
        val (first, second) = Achievement.ARCADE_DEPTH.levels

        assertEquals(
            listOf(first),
            reachedLevels(
                Achievement.ARCADE_DEPTH,
                listOf(
                    session(ARCADE_MIX, EarLesson.INTERVAL_THIRD, first),
                    session(ARCADE_GAME, EarLesson.INTERVAL_THIRD, second),
                ),
            ),
        )
    }

    @Test
    fun `모든 게임의 뱃지는 가장 얕게 내려간 게임으로 정하고, 하나라도 해 보지 않았으면 없다`() {
        val (first, second) = Achievement.EVERY_GAME_DEPTH.levels
        val everyGame = ArcadeGame.entries.mapIndexed { index, game ->
            val lesson = EarLesson.entries.first { it.questions.game == game }
            session(ARCADE_GAME, lesson, if (index == 0) first else second)
        }

        assertEquals(listOf(first), reachedLevels(Achievement.EVERY_GAME_DEPTH, everyGame))
        assertEquals(emptyList<Int>(), reachedLevels(Achievement.EVERY_GAME_DEPTH, everyGame.drop(1)))
    }

    @Test
    fun `이어 온 날이 끊겨도 이룬 단계는 남고, 다음 단계는 지금 이어지는 날로 다시 쌓는다`() {
        val (first, second) = Achievement.PRACTICE_STREAK.levels
        val broken = PracticeStreak(days = 1, longestDays = first, isTodayDone = true)

        assertEquals(listOf(first), reachedLevels(Achievement.PRACTICE_STREAK, streak = broken))
        assertEquals(1, goals(Achievement.PRACTICE_STREAK, streak = broken).single { it.badge.level == second }.current)
    }

    @Test
    fun `갈래의 뱃지는 앞 단계의 과까지 모두 통과해야 받는다`() {
        val achievement = Achievement.INTERVAL_EAR
        val lessons = EarLesson.entries.filter { it.track == achievement.track }.groupBy { it.stage }
        val (firstStage, secondStage) = achievement.levels
        val first = lessons.getValue(firstStage).toSet()
        val second = lessons.getValue(secondStage).toSet()

        assertEquals(emptyList<Int>(), reachedLevels(achievement, passedLessons = first.drop(1).toSet()))
        assertEquals(emptyList<Int>(), reachedLevels(achievement, passedLessons = second))
        assertEquals(listOf(firstStage), reachedLevels(achievement, passedLessons = first))
        assertEquals(listOf(firstStage, secondStage), reachedLevels(achievement, passedLessons = first + second))
    }
}
