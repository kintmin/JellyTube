package com.kintmin.domain.ear_training.usecase

import com.kintmin.domain.ear_training.model.Achievement
import com.kintmin.domain.ear_training.model.Badge
import com.kintmin.domain.ear_training.model.EarnedBadge
import com.kintmin.domain.ear_training.repository.EarnedBadgeRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class FetchNewBadgesFlowUseCaseTest {

    @Test
    fun `그 시각부터 받은 것만, 한 업적에서는 가장 높은 단계만 준다`() = runTest {
        val (first, second, third) = Achievement.ARCADE_DEPTH.levels.map { Badge(Achievement.ARCADE_DEPTH, it) }
        val other = Badge(Achievement.ARCADE_HIT_STREAK, Achievement.ARCADE_HIT_STREAK.levels.first())
        val repository = mockk<EarnedBadgeRepository> {
            every { getEarnedBadgeListFlow() } returns flowOf(
                listOf(EarnedBadge(first, 99), EarnedBadge(third, 100), EarnedBadge(second, 100), EarnedBadge(other, 150)),
            )
        }

        assertEquals(setOf(third, other), FetchNewBadgesFlowUseCase(repository)(sinceMillis = 100).first().toSet())
    }
}
