package com.kintmin.domain.ear_training.usecase

import com.kintmin.domain.ear_training.model.AnsweredSession
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarTrainingMode
import com.kintmin.domain.ear_training.model.EarTrainingMode.ARCADE_GAME
import com.kintmin.domain.ear_training.model.EarTrainingMode.ARCADE_MIX
import com.kintmin.domain.ear_training.model.EarTrainingMode.CHOICE_EXAM
import com.kintmin.domain.ear_training.model.EarTrainingMode.CUSTOM_PRACTICE
import com.kintmin.domain.ear_training.model.EarTrainingMode.LESSON
import com.kintmin.domain.ear_training.model.SeaCreature
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.ear_training.model.TrainingTask
import com.kintmin.domain.ear_training.repository.AnsweredQuestionRepository
import com.kintmin.domain.ear_training.rule.ArcadeRun
import com.kintmin.domain.ear_training.rule.TrainingRun
import com.kintmin.domain.ear_training.rule.arcadeStagesOf
import com.kintmin.domain.ear_training.rule.growthMillimeters
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FetchSeaCreatureGrowthFlowUseCaseTest {

    private fun session(mode: EarTrainingMode, lesson: EarLesson?, correctCount: Int) =
        AnsweredSession(startedAtMillis = 0, mode, lesson, questionCount = correctCount, correctCount)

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
        assertEquals(start, growthOf(session(ARCADE_MIX, EarLesson.INTERVAL_THIRD, correctCount = 0)))
    }

    @Test
    fun `판이 끝났을 때 보여 준 길이만큼 기록에서도 자란다`() = runTest {
        val run = ArcadeRun(arcadeStagesOf(game = null), hitCount = 7, missCount = 3)
        val shown = growthOf().grownBy(run.growthMillimeters).grownBy(run.growthMillimeters)

        val recorded = growthOf(
            session(ARCADE_MIX, EarLesson.INTERVAL_THIRD, correctCount = run.hitCount),
            session(ARCADE_GAME, EarLesson.INTERVAL_THIRD, correctCount = run.hitCount),
        )

        assertEquals(shown, recorded)
    }

    @Test
    fun `트레이닝도 끝났을 때 보여 준 길이만큼 기록에서 자라고, 단계가 높을수록 더 자란다`() = runTest {
        val grown = listOf(EarLesson.INTERVAL_THIRD, EarLesson.INTERVAL_TOGETHER).map { lesson ->
            val tasks = listOf(
                TrainingTask.Lesson(lesson),
                TrainingTask.Review(lesson),
                TrainingTask.Pair(lesson, listOf("MINOR_THIRD", "MAJOR_THIRD")),
            )
            tasks.map { task ->
                val run = TrainingRun(task, results = List(4) { true } + false)
                val recorded = growthOf(session(task.mode, lesson, correctCount = 4))

                assertEquals("$task", growthOf().grownBy(run.growthMillimeters), recorded)
                run.growthMillimeters
            }.distinct().single()
        }

        assertTrue("$grown", grown.first() < grown.last())
    }

    @Test
    fun `시험은 트레이닝만큼, 과가 없는 직접 만든 연습은 트레이닝의 가장 낮은 단계만큼 자란다`() = runTest {
        suspend fun grownIn(mode: EarTrainingMode, lesson: EarLesson?) = growthOf(session(mode, lesson, correctCount = 4))
        val (lowest, highest) = EarLesson.INTERVAL_THIRD to EarLesson.INTERVAL_TOGETHER

        assertEquals(grownIn(LESSON, highest), grownIn(CHOICE_EXAM, highest))
        assertEquals(grownIn(LESSON, lowest), grownIn(CUSTOM_PRACTICE, lesson = null))
    }
}
