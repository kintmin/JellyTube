package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.common.startOfDayMillis
import com.kintmin.domain.ear_training.model.AnsweredSession
import com.kintmin.domain.ear_training.model.ConfusedPair
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarLessonTrack
import com.kintmin.domain.ear_training.model.EarTrainingMode
import com.kintmin.domain.ear_training.model.LessonProgress
import com.kintmin.domain.ear_training.model.TrainingTask
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyTrainingRuleTest {

    private val timeZone = TimeZone.of("Asia/Seoul")
    private val today = LocalDate(2026, 12, 27)

    private fun millisOn(daysAgo: Int): Long = today.plus(-daysAgo, DateTimeUnit.DAY).startOfDayMillis(timeZone) + 1

    private fun passed(daysAgo: Int, daysUntilReview: Int?) =
        LessonProgress(passedAtMillis = millisOn(daysAgo), reviewCount = 0, daysUntilReview = daysUntilReview)

    private fun pairOf(lesson: EarLesson, vararg choices: String) =
        ConfusedPair(lesson, choices.toList(), missCounts = mapOf(choices.first() to 1), solvedDayCount = 0, lastMissedAtMillis = 0)

    private fun session(mode: EarTrainingMode, lesson: EarLesson, daysAgo: Int = 0, questionCount: Int = TrainingRun.SHORT_RUN_COUNT) =
        AnsweredSession(millisOn(daysAgo), mode, lesson, questionCount, correctCount = 0)

    private fun tasksOf(
        progresses: Map<EarLesson, LessonProgress> = emptyMap(),
        confusedPairs: List<ConfusedPair> = emptyList(),
        sessions: List<AnsweredSession> = emptyList(),
    ): List<TrainingTask> = dailyTasksOf(progresses, confusedPairs, sessions, today, timeZone)

    @Test
    fun `처음에는 첫 과만 권한다`() {
        assertEquals(listOf(TrainingTask.Lesson(EarLesson.entries.first())), tasksOf())
    }

    @Test
    fun `새 과는 가장 최근에 통과한 과의 다음이고 이미 통과한 과는 건너뛴다`() {
        val fromTheMiddle = mapOf(
            EarLesson.entries[0] to passed(9, null),
            EarLesson.entries[20] to passed(3, null),
            EarLesson.entries[21] to passed(4, null),
        )
        val untilTheEnd = mapOf(EarLesson.entries.first() to passed(9, null), EarLesson.entries.last() to passed(3, null))

        assertEquals(listOf(TrainingTask.Lesson(EarLesson.entries[22])), tasksOf(fromTheMiddle))
        assertEquals(listOf(TrainingTask.Lesson(EarLesson.entries[1])), tasksOf(untilTheEnd))
        assertEquals(emptyList<TrainingTask>(), tasksOf(EarLesson.entries.associateWith { passed(9, null) }))
    }

    @Test
    fun `한 갈래 안에서 권하는 과는 다른 갈래에서 통과한 것에 밀리지 않는다`() {
        val intervals = EarLesson.entries.filter { it.track == EarLessonTrack.INTERVAL }
        val progresses = mapOf(intervals[2] to passed(9, null), EarLesson.entries.last() to passed(1, null))

        assertEquals(intervals[3], nextLessonOf(intervals, progresses))
        assertEquals("아무것도 통과하지 않은 갈래", intervals.first(), nextLessonOf(intervals, progresses - intervals[2]))
    }

    @Test
    fun `때가 된 복습을 오래 밀린 것부터 내고 한꺼번에 다 내지 않는다`() {
        val overdue = EarLesson.entries.take(10).withIndex().associate { (index, lesson) -> lesson to passed(20, daysUntilReview = -index) }
        val notYet = mapOf(EarLesson.entries[10] to passed(20, daysUntilReview = 1))

        val reviews = tasksOf(overdue + notYet).filterIsInstance<TrainingTask.Review>().map { it.lesson }

        assertTrue(reviews.isNotEmpty() && reviews.size < overdue.size)
        assertEquals(overdue.keys.reversed().take(reviews.size), reviews)

        // 하나를 하면 그만큼 줄고, 밀린 다른 것으로 채워지지 않는다.
        val afterOne = tasksOf(overdue - reviews.first(), sessions = listOf(session(EarTrainingMode.REVIEW, reviews.first())))
        assertEquals(reviews.drop(1), afterOne.filterIsInstance<TrainingTask.Review>().map { it.lesson })
    }

    @Test
    fun `오늘 다 풀고도 마치지 못한 복습은 오늘 다시 내지 않고, 풀다 나간 것은 다시 낸다`() {
        val lesson = EarLesson.INTERVAL_FIFTH
        val progresses = mapOf(lesson to passed(3, daysUntilReview = -2))
        fun reviewsAfter(session: AnsweredSession) = tasksOf(progresses, sessions = listOf(session)).filterIsInstance<TrainingTask.Review>()

        assertEquals(0, reviewsAfter(session(EarTrainingMode.REVIEW, lesson)).size)
        assertEquals(1, reviewsAfter(session(EarTrainingMode.REVIEW, lesson, daysAgo = 1)).size)
        assertEquals(1, reviewsAfter(session(EarTrainingMode.REVIEW, lesson, questionCount = 1)).size)
    }

    @Test
    fun `오늘 새 과를 통과했거나 풀어 봤으면 새 과를 더 권하지 않는다`() {
        val first = EarLesson.entries.first()

        assertEquals(emptyList<TrainingTask>(), tasksOf(mapOf(first to passed(daysAgo = 0, daysUntilReview = 1))))
        assertEquals(emptyList<TrainingTask>(), tasksOf(sessions = listOf(session(EarTrainingMode.LESSON, first))))
        assertEquals(
            listOf(TrainingTask.Lesson(first)),
            tasksOf(sessions = listOf(session(EarTrainingMode.LESSON, first, daysAgo = 1), session(EarTrainingMode.ARCADE_MIX, first))),
        )
    }

    @Test
    fun `헷갈린 짝은 하루에 하나이고, 오늘 할 과가 가리는 두 소리면 다음 짝을 낸다`() {
        val triads = pairOf(EarLesson.INTERVAL_THIRD, "MINOR_THIRD", "MAJOR_THIRD")
        val next = pairOf(EarLesson.CHORD_TRIAD, "MAJOR", "MINOR")
        val passedFirst = mapOf(EarLesson.INTERVAL_THIRD to passed(daysAgo = 1, daysUntilReview = 0))
        fun pairsOf(sessions: List<AnsweredSession> = emptyList()) =
            tasksOf(passedFirst, listOf(triads, next), sessions).filterIsInstance<TrainingTask.Pair>()

        assertEquals(listOf(TrainingTask.Pair(next.lesson, next.choices)), pairsOf())
        assertEquals(
            listOf(TrainingTask.Pair(triads.lesson, triads.choices)),
            pairsOf(listOf(session(EarTrainingMode.REVIEW, EarLesson.INTERVAL_THIRD))),
        )
        assertEquals(emptyList<TrainingTask>(), pairsOf(listOf(session(EarTrainingMode.CONFUSED_PAIR, EarLesson.CHORD_TRIAD))))
    }

    @Test
    fun `오늘 마친 연습은 같은 과를 거듭 복습해도 하나로 세고 풀다 나간 것과 어제 한 것은 세지 않는다`() {
        val lesson = EarLesson.INTERVAL_THIRD
        val progresses = mapOf(lesson to passed(daysAgo = 3, daysUntilReview = 0))
        fun countAfter(vararg sessions: AnsweredSession) = doneDailyTaskCountOf(progresses, sessions.toList(), today, timeZone)

        assertEquals(1, countAfter(session(EarTrainingMode.REVIEW, lesson), session(EarTrainingMode.REVIEW, lesson)))
        assertEquals(0, countAfter(session(EarTrainingMode.REVIEW, lesson, questionCount = 1), session(EarTrainingMode.REVIEW, lesson, daysAgo = 1)))
        assertEquals(
            "복습과 짝과 새 과",
            3,
            countAfter(
                session(EarTrainingMode.REVIEW, lesson),
                session(EarTrainingMode.CONFUSED_PAIR, lesson),
                session(EarTrainingMode.LESSON, EarLesson.CHORD_TRIAD),
            ),
        )
    }

    @Test
    fun `복습, 헷갈린 짝, 새 과의 차례로 낸다`() {
        val tasks = tasksOf(
            progresses = mapOf(EarLesson.CHORD_TRIAD to passed(daysAgo = 2, daysUntilReview = -1)),
            confusedPairs = listOf(pairOf(EarLesson.INTERVAL_THIRD, "MINOR_THIRD", "MAJOR_THIRD")),
        )

        assertEquals(listOf(EarTrainingMode.REVIEW, EarTrainingMode.CONFUSED_PAIR, EarTrainingMode.LESSON), tasks.map { it.mode })
    }
}
