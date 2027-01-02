package com.kintmin.domain.ear_training.usecase

import com.kintmin.domain.ear_training.model.AnsweredSession
import com.kintmin.domain.ear_training.model.ArcadeGame
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarTrainingMode
import com.kintmin.domain.ear_training.repository.AnsweredQuestionRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FetchLastArcadeGameUseCaseTest {

    private fun session(startedAtMillis: Long, mode: EarTrainingMode, lesson: EarLesson) =
        AnsweredSession(startedAtMillis, mode, lesson, questionCount = 3, correctCount = 0)

    private suspend fun lastGameOf(vararg sessions: AnsweredSession): ArcadeGame? {
        val repository = mockk<AnsweredQuestionRepository> {
            every { getAnsweredSessionListFlow() } returns flowOf(sessions.toList())
        }
        return FetchLastArcadeGameUseCase(repository)()
    }

    @Test
    fun `나중에 섞어서 한 판이나 트레이닝을 했어도 하나만 골라 마지막으로 한 게임이다`() = runTest {
        val game = lastGameOf(
            session(startedAtMillis = 2, EarTrainingMode.ARCADE_GAME, EarLesson.CHORD_TRIAD),
            session(startedAtMillis = 1, EarTrainingMode.ARCADE_GAME, EarLesson.INTERVAL_THIRD),
            session(startedAtMillis = 3, EarTrainingMode.ARCADE_MIX, EarLesson.DEGREE_MAJOR),
            session(startedAtMillis = 4, EarTrainingMode.LESSON, EarLesson.DEGREE_MAJOR),
        )

        assertEquals(ArcadeGame.CHORD_KIND, game)
    }

    @Test
    fun `하나만 골라 한 적이 없으면 없다`() = runTest {
        assertNull(lastGameOf(session(startedAtMillis = 1, EarTrainingMode.ARCADE_MIX, EarLesson.CHORD_TRIAD)))
    }
}
