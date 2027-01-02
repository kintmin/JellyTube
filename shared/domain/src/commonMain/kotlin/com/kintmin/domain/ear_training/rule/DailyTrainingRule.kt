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
    // 몇 문제만 풀고 나간 것은 한 것으로 치지 않는다.
    val doneToday = sessions.filter {
        it.questionCount >= TrainingRun.SHORT_RUN_COUNT && dateOf(it.startedAtMillis, timeZone) == today
    }
    val reviewed = doneToday.filter { it.mode == EarTrainingMode.REVIEW }.mapNotNull { it.lesson }.toSet()
    val reviews = progresses.entries
        .filter { (lesson, progress) -> progress.isReviewDue && lesson !in reviewed }
        .sortedBy { it.value.daysUntilReview }
        .map { it.key }
        .take((MAX_REVIEWS_A_DAY - reviewed.size).coerceAtLeast(0))

    val hasLearned = progresses.values.any { dateOf(it.passedAtMillis, timeZone) == today } ||
        doneToday.any { it.mode == EarTrainingMode.LESSON && it.lesson !in progresses }
    val newLesson = if (hasLearned) null else nextLessonOf(EarLesson.entries, progresses)

    // 보기가 둘뿐인 과를 하는 날에 그 두 소리를 또 가리면 같은 연습을 두 번 한다.
    val planned = (reviews + listOfNotNull(newLesson)).map { it.questions.choiceNames?.toSet() }
    val pair = confusedPairs.firstOrNull { it.choices.toSet() !in planned }
        .takeIf { doneToday.none { it.mode == EarTrainingMode.CONFUSED_PAIR } }

    return reviews.map(TrainingTask::Review) + listOfNotNull(
        pair?.let { TrainingTask.Pair(it.lesson, it.choices) },
        newLesson?.let(TrainingTask::Lesson),
    )
}

/** [lessons] 에서 새로 권하는 과. 가장 최근에 통과한 과의 다음부터 찾고, 끝까지 통과했으면 건너뛴 앞의 과로 돌아간다. */
fun nextLessonOf(lessons: List<EarLesson>, progresses: Map<EarLesson, LessonProgress>): EarLesson? {
    val latest = lessons.filter { it in progresses }.maxByOrNull { progresses.getValue(it).passedAtMillis }
    val following = lessons.drop(lessons.indexOf(latest) + 1)
    return (following + lessons).firstOrNull { it !in progresses }
}
