package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.AnsweredSession
import com.kintmin.domain.ear_training.model.ConfusedPair
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarTrainingMode
import com.kintmin.domain.ear_training.model.LessonProgress
import com.kintmin.domain.ear_training.model.TrainingTask
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

private const val MAX_REVIEWS_A_DAY = 3

/** 오늘 남은 연습. 때가 된 복습, 가장 많이 헷갈린 짝, 새 과의 차례다. */
fun dailyTasksOf(
    progresses: Map<EarLesson, LessonProgress>,
    confusedPairs: List<ConfusedPair>,
    sessions: List<AnsweredSession>,
    today: LocalDate,
    timeZone: TimeZone,
): List<TrainingTask> {
    val done = doneTodayOf(progresses, sessions, today, timeZone)
    val reviews = progresses.entries
        .filter { (lesson, progress) -> progress.isReviewDue && lesson !in done.reviews }
        .sortedBy { it.value.daysUntilReview }
        .map { it.key }
        .take((MAX_REVIEWS_A_DAY - done.reviews.size).coerceAtLeast(0))

    val newLesson = if (done.hasLearned) null else nextLessonOf(EarLesson.entries, progresses)

    // 보기가 둘뿐인 과를 하는 날에 그 두 소리를 또 가리면 같은 연습을 두 번 한다.
    val planned = (reviews + listOfNotNull(newLesson)).map { it.questions.choiceNames?.toSet() }
    val pair = confusedPairs.firstOrNull { it.choices.toSet() !in planned }
        .takeIf { !done.hasPracticedPair }

    return reviews.map(TrainingTask::Review) + listOfNotNull(
        pair?.let { TrainingTask.Pair(it.lesson, it.choices) },
        newLesson?.let(TrainingTask::Lesson),
    )
}

/** 오늘의 연습 가운데 오늘 이미 마친 것의 수. */
fun doneDailyTaskCountOf(
    progresses: Map<EarLesson, LessonProgress>,
    sessions: List<AnsweredSession>,
    today: LocalDate,
    timeZone: TimeZone,
): Int = doneTodayOf(progresses, sessions, today, timeZone).run {
    reviews.size.coerceAtMost(MAX_REVIEWS_A_DAY) + listOf(hasLearned, hasPracticedPair).count { it }
}

/** 오늘 이미 한 것. 몇 문제만 풀고 나간 것은 한 것으로 치지 않는다. */
private data class DoneToday(val reviews: Set<EarLesson>, val hasLearned: Boolean, val hasPracticedPair: Boolean)

private fun doneTodayOf(
    progresses: Map<EarLesson, LessonProgress>,
    sessions: List<AnsweredSession>,
    today: LocalDate,
    timeZone: TimeZone,
): DoneToday {
    val done = sessions.filter { it.questionCount >= TrainingRun.SHORT_RUN_COUNT && dateOf(it.startedAtMillis, timeZone) == today }
    return DoneToday(
        reviews = done.filter { it.mode == EarTrainingMode.REVIEW }.mapNotNull { it.lesson }.toSet(),
        hasLearned = progresses.values.any { dateOf(it.passedAtMillis, timeZone) == today } ||
            done.any { it.mode == EarTrainingMode.LESSON && it.lesson !in progresses },
        hasPracticedPair = done.any { it.mode == EarTrainingMode.CONFUSED_PAIR },
    )
}

/** [lessons] 에서 새로 권하는 과. 가장 최근에 통과한 과의 다음부터 찾고, 끝까지 통과했으면 건너뛴 앞의 과로 돌아간다. */
fun nextLessonOf(lessons: List<EarLesson>, progresses: Map<EarLesson, LessonProgress>): EarLesson? {
    val latest = lessons.filter { it in progresses }.maxByOrNull { progresses.getValue(it).passedAtMillis }
    val following = lessons.drop(lessons.indexOf(latest) + 1)
    return (following + lessons).firstOrNull { it !in progresses }
}
