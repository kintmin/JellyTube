package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.TrainingTask
import com.kintmin.domain.ear_training.rule.TrainingRun.Companion.SHORT_RUN_COUNT
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrainingRunTest {

    private fun TrainingRun.answered(vararg results: Boolean) = results.fold(this) { run, isCorrect -> run.answered(isCorrect) }

    private fun TrainingRun.answeredAll(count: Int, isCorrect: Boolean) = answered(*BooleanArray(count) { isCorrect })

    /** 새 소리를 둘 중에 고르기를 마친 판. */
    private fun mixedRunOf(lesson: EarLesson): TrainingRun =
        generateSequence(TrainingRun(TrainingTask.Lesson(lesson))) { it.answered(true) }.first { !it.isIntroductory }

    @Test
    fun `새 소리가 있는 과는 짝을 돌아가며 둘 중에 고른 다음 모든 보기에서 고른다`() {
        val lesson = EarLesson.CHORD_DIMINISHED_AUGMENTED
        val runs = generateSequence(TrainingRun(TrainingTask.Lesson(lesson))) { it.answered(true) }.take(SHORT_RUN_COUNT + 1).toList()

        val asked = runs.map { it.nextQuestions.choiceNames }

        assertEquals(lesson.introductoryPairs.toSet(), asked.dropLast(1).toSet())
        assertEquals(lesson.questions.choiceNames, asked.last())
        assertEquals(listOf(0, SHORT_RUN_COUNT), runs.indices.filter { runs[it].startsStep })
    }

    @Test
    fun `둘 중에 고르기는 다 틀려도 섞어 고르기로 넘어가고 통과에 들지 않는다`() {
        val run = TrainingRun(TrainingTask.Lesson(EarLesson.INTERVAL_FIFTH)).answeredAll(SHORT_RUN_COUNT, isCorrect = false)

        assertFalse(run.isIntroductory)
        assertTrue(run.answeredAll(run.goal.required, isCorrect = true).isPassed)
    }

    @Test
    fun `통과는 최근에 푼 것으로 정하고 통과하면 바로 끝난다`() {
        EarLesson.entries.forEach { lesson ->
            val missed = mixedRunOf(lesson).answeredAll(count = 2, isCorrect = false)
            val almost = missed.answeredAll(missed.goal.required - 1, isCorrect = true)

            assertFalse("$lesson", almost.isPassed || almost.isOver)
            assertTrue("$lesson", almost.answered(true).run { isPassed && isOver })
        }
    }

    @Test
    fun `통과하지 못해도 정한 수에서 끝난다`() {
        EarLesson.entries.forEach { lesson ->
            val run = mixedRunOf(lesson)
            val last = run.answeredAll(run.goal.limit - 1, isCorrect = false)

            assertFalse("$lesson", last.isOver)
            assertTrue("$lesson", last.answered(true).run { isOver && !isPassed })
        }
    }

    @Test
    fun `보기가 둘인 과는 보기가 많은 과보다 더 맞혀야 통과한다`() {
        val two = TrainingTask.Lesson(EarLesson.INTERVAL_THIRD).goal
        val more = TrainingTask.Lesson(EarLesson.INTERVAL_FIFTH).goal

        assertEquals(more.window, two.window)
        assertTrue(two.required > more.required)
    }

    @Test
    fun `복습과 헷갈린 짝은 기준을 넘어도 정한 만큼 다 푼다`() {
        val lesson = EarLesson.INTERVAL_FIFTH
        val pair = listOf("MAJOR_THIRD", "PERFECT_FIFTH")

        listOf(TrainingTask.Review(lesson), TrainingTask.Pair(lesson, pair)).forEach { task ->
            val run = TrainingRun(task)
            val passed = run.answeredAll(run.goal.required, isCorrect = true)

            assertFalse("$task", run.isIntroductory || passed.isOver)
            assertTrue("$task", passed.answered(false).run { isOver && isPassed })
        }
        assertEquals(lesson.questions.choiceNames, TrainingRun(TrainingTask.Review(lesson)).nextQuestions.choiceNames)
        assertEquals(pair, TrainingRun(TrainingTask.Pair(lesson, pair)).nextQuestions.choiceNames)
    }
}
