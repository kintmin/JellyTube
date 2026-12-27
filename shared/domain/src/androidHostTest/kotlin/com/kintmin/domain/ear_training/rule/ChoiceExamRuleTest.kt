package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.AnsweredSession
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarTrainingMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChoiceExamRuleTest {

    private val EarLesson.choices get() = questions.choiceNames.orEmpty().toSet()

    @Test
    fun `시험은 정한 수만큼 그 단계의 과만 묻고 같은 과의 문제는 이어서 낸다`() {
        CHOICE_EXAM_STAGES.forEach { stage ->
            val lessons = choiceExamLessonsOf(stage)

            assertEquals(CHOICE_EXAM_QUESTION_COUNT, lessons.size)
            assertEquals(setOf(stage), lessons.map { it.stage }.toSet())
            assertEquals("$stage", lessons.distinct().size, 1 + lessons.zipWithNext().count { (one, next) -> one != next })
        }
    }

    @Test
    fun `그 단계에서 하나를 고르는 소리는 빠짐없이 묻고 종류마다 고르게 나눈다`() {
        CHOICE_EXAM_STAGES.forEach { stage ->
            val asked = choiceExamLessonsOf(stage)
            val counts = asked.groupingBy { it }.eachCount().values

            EarLesson.entries.filter { it.stage == stage && it.questions.choiceNames != null }.forEach { lesson ->
                val sameQuestions = asked.filter { it.questions::class == lesson.questions::class }
                assertTrue("$lesson", sameQuestions.any { it.choices.containsAll(lesson.choices) })
            }
            assertTrue("$stage $counts", counts.max() - counts.min() <= 1)
        }
    }

    private fun session(
        correctCount: Int,
        questionCount: Int = CHOICE_EXAM_QUESTION_COUNT,
        lesson: EarLesson = EarLesson.INTERVAL_FIFTH,
        mode: EarTrainingMode = EarTrainingMode.CHOICE_EXAM,
    ) = AnsweredSession(startedAtMillis = 0, mode, lesson, questionCount, correctCount)

    @Test
    fun `단계마다 끝까지 본 시험의 가장 높은 점수만 남는다`() {
        val half = CHOICE_EXAM_QUESTION_COUNT / 2
        val bests = choiceExamBestsOf(
            listOf(
                session(half),
                session(correctCount = 0),
                // 중간에 나간 시험은 맞힌 것이 더 많아도 점수가 없다.
                session(correctCount = CHOICE_EXAM_QUESTION_COUNT - 1, questionCount = CHOICE_EXAM_QUESTION_COUNT - 1),
                session(correctCount = CHOICE_EXAM_QUESTION_COUNT, lesson = EarLesson.DEGREE_MINOR),
                session(correctCount = CHOICE_EXAM_QUESTION_COUNT, lesson = EarLesson.INTERVAL_SIXTH, mode = EarTrainingMode.LESSON),
            ),
        )

        assertEquals(mapOf(1 to choiceExamScoreOf(half), 2 to 100), bests)
    }
}
