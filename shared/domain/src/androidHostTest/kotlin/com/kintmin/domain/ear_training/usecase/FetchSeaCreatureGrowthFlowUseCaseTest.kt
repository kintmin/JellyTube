package com.kintmin.domain.ear_training.usecase

import com.kintmin.domain.ear_training.model.AnsweredSession
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarTrainingMode.ARCADE_GAME
import com.kintmin.domain.ear_training.model.EarTrainingMode.ARCADE_MIX
import com.kintmin.domain.ear_training.model.SeaCreature
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.ear_training.repository.AnsweredQuestionRepository
import com.kintmin.domain.ear_training.rule.ArcadeRun
import com.kintmin.domain.ear_training.rule.arcadeStagesOf
import com.kintmin.domain.ear_training.rule.growthMillimeters
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class FetchSeaCreatureGrowthFlowUseCaseTest {

    private suspend fun growthOf(vararg sessions: AnsweredSession): SeaCreatureGrowth {
        val repository = mockk<AnsweredQuestionRepository> {
            every { getAnsweredSessionListFlow() } returns flowOf(sessions.toList())
        }
        return FetchSeaCreatureGrowthFlowUseCase(repository)().first()
    }

    @Test
    fun `아무것도 맞히지 않았으면 첫 생물에서 시작한다`() = runTest {
        val start = SeaCreatureGrowth(SeaCreature.entries.first().metAtMillimeters)

        assertEquals(start, growthOf())
        assertEquals(start, growthOf(AnsweredSession(ARCADE_MIX, EarLesson.INTERVAL_THIRD, correctCount = 0)))
    }

    @Test
    fun `판이 끝났을 때 보여 준 길이만큼 기록에서도 자란다`() = runTest {
        val run = ArcadeRun(arcadeStagesOf(game = null), hitCount = 7, missCount = 3)
        val shown = growthOf().grownBy(run.growthMillimeters).grownBy(run.growthMillimeters)

        val recorded = growthOf(
            AnsweredSession(ARCADE_MIX, EarLesson.INTERVAL_THIRD, correctCount = run.hitCount),
            AnsweredSession(ARCADE_GAME, EarLesson.INTERVAL_THIRD, correctCount = run.hitCount),
        )

        assertEquals(shown, recorded)
    }
}
