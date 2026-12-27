package com.kintmin.domain.ear_training.usecase

import com.kintmin.domain.ear_training.model.AnsweredSession
import com.kintmin.domain.ear_training.model.ArcadeGame
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarTrainingMode
import com.kintmin.domain.ear_training.model.EarTrainingMode.ARCADE_GAME
import com.kintmin.domain.ear_training.model.EarTrainingMode.ARCADE_MIX
import com.kintmin.domain.ear_training.repository.AnsweredQuestionRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class FetchArcadeBestFlowUseCaseTest {

    private fun session(mode: EarTrainingMode, lesson: EarLesson, correctCount: Int) =
        AnsweredSession(startedAtMillis = 0, mode, lesson, questionCount = correctCount + 3, correctCount)

    private suspend fun bestOf(vararg sessions: AnsweredSession): Map<ArcadeGame?, Int> {
        val repository = mockk<AnsweredQuestionRepository> {
            every { getAnsweredSessionListFlow() } returns flowOf(sessions.toList())
        }
        return FetchArcadeBestFlowUseCase(repository)().first()
    }

    @Test
    fun `같은 게임이면 과가 달라도 가장 많이 맞힌 판이 최고 기록이다`() = runTest {
        val best = bestOf(
            session(ARCADE_GAME, EarLesson.INTERVAL_THIRD, correctCount = 4),
            session(ARCADE_GAME, EarLesson.INTERVAL_OCTAVE, correctCount = 9),
            session(ARCADE_GAME, EarLesson.INTERVAL_FIFTH, correctCount = 6),
        )

        assertEquals(mapOf<ArcadeGame?, Int>(ArcadeGame.INTERVAL to 9), best)
    }

    @Test
    fun `섞어서 한 판의 기록은 게임의 기록과 섞이지 않는다`() = runTest {
        val best = bestOf(
            session(ARCADE_MIX, EarLesson.INTERVAL_THIRD, correctCount = 20),
            session(ARCADE_GAME, EarLesson.INTERVAL_THIRD, correctCount = 3),
        )

        assertEquals(mapOf(null to 20, ArcadeGame.INTERVAL to 3), best)
    }

    @Test
    fun `하나도 맞히지 못한 판도 해 본 것으로 친다`() = runTest {
        val best = bestOf(session(ARCADE_GAME, EarLesson.DEGREE_MAJOR, correctCount = 0))

        assertEquals(mapOf<ArcadeGame?, Int>(ArcadeGame.PITCH to 0), best)
    }

    @Test
    fun `트레이닝에서 맞힌 것은 아케이드의 기록이 되지 않는다`() = runTest {
        val training = EarTrainingMode.entries - setOf(ARCADE_MIX, ARCADE_GAME)

        val best = bestOf(
            session(ARCADE_GAME, EarLesson.INTERVAL_THIRD, correctCount = 3),
            *training.map { session(it, EarLesson.INTERVAL_THIRD, correctCount = 18) }.toTypedArray(),
        )

        assertEquals(mapOf<ArcadeGame?, Int>(ArcadeGame.INTERVAL to 3), best)
    }
}
