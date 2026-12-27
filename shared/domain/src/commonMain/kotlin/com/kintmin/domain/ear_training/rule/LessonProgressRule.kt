package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.LessonProgress
import com.kintmin.domain.ear_training.model.PassedTraining
import com.kintmin.domain.ear_training.model.TrainingTask
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** 앞의 것을 마친 날부터 다음 복습 날까지의 날수. */
private val DAYS_TO_REVIEW = listOf(1, 3, 7)

/** 통과한 과가 거치는 복습의 수. */
val LESSON_REVIEW_COUNT: Int = DAYS_TO_REVIEW.size

/** 통과한 과가 복습까지 어디에 와 있는지. 다음 복습 날이 되기 전에 다시 기준을 넘긴 것은 복습으로 세지 않는다. */
fun lessonProgressesOf(
    passedTrainings: List<PassedTraining>,
    today: LocalDate,
    timeZone: TimeZone,
): Map<EarLesson, LessonProgress> = passedTrainings
    .filter { it.task !is TrainingTask.Pair }
    .sortedBy { it.passedAtMillis }
    .groupBy { it.task.lesson }
    .mapValues { (_, passed) ->
        val dates = passed.map { dateOf(it.passedAtMillis, timeZone) }
        val counted = dates.drop(1).fold(listOf(dates.first())) { counted, date ->
            val reviewDate = counted.nextReviewDate
            if (reviewDate != null && date >= reviewDate) counted + date else counted
        }
        LessonProgress(
            passedAtMillis = passed.first().passedAtMillis,
            reviewCount = counted.size - 1,
            daysUntilReview = counted.nextReviewDate?.let(today::daysUntil),
        )
    }

/** 통과한 날부터 복습한 날까지 차례로 담은 것의 다음 복습 날. */
private val List<LocalDate>.nextReviewDate: LocalDate?
    get() = DAYS_TO_REVIEW.getOrNull(size - 1)?.let { last().plus(it, DateTimeUnit.DAY) }

internal fun dateOf(millis: Long, timeZone: TimeZone): LocalDate = Instant.fromEpochMilliseconds(millis).toLocalDateTime(timeZone).date
