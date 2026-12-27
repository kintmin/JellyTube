package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.common.startOfDayMillis
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.LessonProgress
import com.kintmin.domain.ear_training.model.PassedTraining
import com.kintmin.domain.ear_training.model.TrainingTask
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LessonProgressRuleTest {

    private val lesson = EarLesson.INTERVAL_THIRD
    private val timeZone = TimeZone.of("Asia/Seoul")
    private val firstDay = LocalDate(2026, 12, 1)

    /** [day] 는 통과한 날에서 센 날수다. */
    private fun passedOn(day: Int, task: TrainingTask) =
        PassedTraining(firstDay.plus(day, DateTimeUnit.DAY).startOfDayMillis(timeZone) + 1, task)

    private fun progressOn(today: Int, vararg reviewDays: Int): LessonProgress {
        val passed = listOf(passedOn(0, TrainingTask.Lesson(lesson))) + reviewDays.map { passedOn(it, TrainingTask.Review(lesson)) }
        return lessonProgressesOf(passed.shuffled(), firstDay.plus(today, DateTimeUnit.DAY), timeZone).getValue(lesson)
    }

    /** 통과한 날과 복습 날. 때가 된 날마다 바로 복습한 것이다. */
    private val days: List<Int> = generateSequence(listOf(0)) { days ->
        progressAfter(days).daysUntilReview?.let { days + (days.last() + it) }
    }.last()
    private val gaps: List<Int> = days.zipWithNext { from, to -> to - from }

    private fun progressAfter(days: List<Int>) = progressOn(days.last(), *days.drop(1).toIntArray())

    @Test
    fun `복습은 뒤로 갈수록 사이가 벌어지고 다 마치면 더 권하지 않는다`() {
        assertEquals(LESSON_REVIEW_COUNT, gaps.size)
        assertEquals(gaps.sorted(), gaps)
        assertTrue(gaps.first() < gaps.last())

        assertNull(progressAfter(days).daysUntilReview)
        assertFalse(progressAfter(days).isReviewDue)
    }

    @Test
    fun `복습 날이 되기 전에 다시 기준을 넘긴 것은 복습으로 세지 않는다`() {
        val early = progressOn(gaps.first(), 0, gaps.first() - 1)

        assertEquals(0, early.reviewCount)
        assertTrue(early.isReviewDue)
    }

    @Test
    fun `늦게 복습하면 다음 복습은 늦게 한 날부터 센다`() {
        val lateDay = gaps.first() + 10

        val progress = progressOn(lateDay, lateDay)

        assertEquals(1, progress.reviewCount)
        assertEquals(gaps[1], progress.daysUntilReview)
    }

    @Test
    fun `때가 된 뒤에 과를 처음부터 다시 통과한 것도 복습으로 센다`() {
        val passed = listOf(passedOn(0, TrainingTask.Lesson(lesson)), passedOn(gaps.first(), TrainingTask.Lesson(lesson)))

        val progress = lessonProgressesOf(passed, firstDay.plus(gaps.first(), DateTimeUnit.DAY), timeZone).getValue(lesson)

        assertEquals(1, progress.reviewCount)
        assertEquals(passed.first().passedAtMillis, progress.passedAtMillis)
    }

    @Test
    fun `헷갈린 짝을 맞힌 것은 과를 통과한 것이 아니다`() {
        val passed = listOf(passedOn(0, TrainingTask.Pair(lesson, listOf("MINOR_THIRD", "MAJOR_THIRD"))))

        assertEquals(emptyMap<EarLesson, LessonProgress>(), lessonProgressesOf(passed, firstDay, timeZone))
    }
}
