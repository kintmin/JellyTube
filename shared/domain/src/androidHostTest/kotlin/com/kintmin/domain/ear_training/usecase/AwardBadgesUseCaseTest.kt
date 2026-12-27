package com.kintmin.domain.ear_training.usecase

import com.kintmin.domain.ear_training.model.Achievement
import com.kintmin.domain.ear_training.model.AnsweredSession
import com.kintmin.domain.ear_training.model.Badge
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarTrainingMode
import com.kintmin.domain.ear_training.model.EarnedBadge
import com.kintmin.domain.ear_training.repository.AnsweredQuestionRepository
import com.kintmin.domain.ear_training.repository.EarnedBadgeRepository
import com.kintmin.domain.ear_training.repository.PassedTrainingRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class AwardBadgesUseCaseTest {

    private val depths = Achievement.ARCADE_DEPTH.levels.map { Badge(Achievement.ARCADE_DEPTH, it) }
    private val sessions = MutableStateFlow(emptyList<AnsweredSession>())

    private val answeredQuestionRepository = mockk<AnsweredQuestionRepository> {
        every { getAnsweredSessionListFlow() } returns sessions
        every { getLongestHitStreakFlow(any()) } returns flowOf(0)
        every { getWrongAnswerListFlow() } returns flowOf(emptyList())
    }
    private val passedTrainingRepository = mockk<PassedTrainingRepository> {
        every { getPassedTrainingListFlow() } returns flowOf(emptyList())
    }

    private class FakeEarnedBadgeRepository(earned: List<EarnedBadge> = emptyList()) : EarnedBadgeRepository {
        val earned = MutableStateFlow(earned)
        val isFull = MutableStateFlow(false)
        val hasFailed = MutableStateFlow(false)

        override suspend fun insertAll(badges: List<EarnedBadge>): Result<Unit> {
            if (isFull.value) {
                hasFailed.value = true
                return Result.failure(IllegalStateException("저장할 자리가 없다"))
            }
            earned.update { it + badges }
            return Result.success(Unit)
        }

        override fun getEarnedBadgeListFlow(): Flow<List<EarnedBadge>> = earned
    }

    private fun awardBadges(earnedBadges: EarnedBadgeRepository) = AwardBadgesUseCase(
        FetchAchievementStatusFlowUseCase(answeredQuestionRepository, passedTrainingRepository, earnedBadges),
        earnedBadges,
        appLog = mockk(relaxed = true),
    )

    private fun diveTo(depth: Int) =
        sessions.update { it + AnsweredSession(it.size.toLong(), EarTrainingMode.ARCADE_MIX, EarLesson.CHORD_TRIAD, depth, depth) }

    private suspend fun FakeEarnedBadgeRepository.awaitDepthBadges(count: Int): List<Badge> =
        earned.first { badges -> badges.count { it.badge in depths } >= count }.map { it.badge }.filter { it in depths }

    @Test
    fun `켜기 전에 이룬 것도, 켠 뒤에 이룬 것도 한 번씩만 준다`() = runTest {
        val earnedBadges = FakeEarnedBadgeRepository()
        diveTo(depths[1].level)
        val awarding = launch { awardBadges(earnedBadges)() }

        assertEquals(depths.take(2), earnedBadges.awaitDepthBadges(count = 2))
        diveTo(depths[2].level)

        assertEquals(depths.take(3), earnedBadges.awaitDepthBadges(count = 3))
        awarding.cancel()
    }

    @Test
    fun `지금은 조건에 못 미쳐도 받아 둔 뱃지는 그대로 두고 나머지만 준다`() = runTest {
        val kept = EarnedBadge(depths.last(), earnedAtMillis = 1)
        val earnedBadges = FakeEarnedBadgeRepository(listOf(kept))
        diveTo(depths.first().level)
        val awarding = launch { awardBadges(earnedBadges)() }

        assertEquals(setOf(depths.first(), depths.last()), earnedBadges.awaitDepthBadges(count = 2).toSet())
        assertEquals(kept, earnedBadges.earned.value.single { it.badge == kept.badge })
        awarding.cancel()
    }

    @Test
    fun `남기지 못한 뱃지는 다음에 답할 때 다시 준다`() = runTest {
        val earnedBadges = FakeEarnedBadgeRepository()
        earnedBadges.isFull.value = true
        diveTo(depths.first().level)
        val awarding = launch { awardBadges(earnedBadges)() }
        earnedBadges.hasFailed.first { it }

        earnedBadges.isFull.value = false
        diveTo(1)

        assertEquals(depths.take(1), earnedBadges.awaitDepthBadges(count = 1))
        awarding.cancel()
    }
}
