package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.ChoiceAnswer
import com.kintmin.domain.ear_training.model.ConfusedPair
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarTrainingMode
import com.kintmin.domain.ear_training.model.NotedPair
import com.kintmin.domain.ear_training.model.PassedTraining
import com.kintmin.domain.ear_training.model.SoundKind
import com.kintmin.domain.ear_training.model.TrainingTask
import com.kintmin.domain.ear_training.model.WrongAnswer
import com.kintmin.domain.ear_training.model.WrongAnswerNote
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

/** 헷갈린 짝이 오답노트에서 빠지려면 맞혀야 하는 날의 수. */
const val DAYS_TO_SOLVE_PAIR = 3

/** 짝마다 얼마나 맞히는지 돌아보는 답의 수. 처음부터 세면 나아진 것이 예전에 틀린 것에 묻힌다. */
internal const val RECENT_ANSWER_COUNT = 20

private val MOST_CONFUSED_FIRST =
    compareByDescending<ConfusedPair> { it.missCounts.values.sum() }.thenByDescending { it.lastMissedAtMillis }

/** 과가 달라도 같은 두 소리면 같다. */
private data class PairKey(val kind: SoundKind, val names: Set<String>)

/** 두 소리를 견줄 수 없는 답이면 null 이다. */
private fun EarLesson.pairKeyOf(names: Set<String>): PairKey? {
    val kind = questions.soundKind ?: return null
    if (names.size != 2 || questions.choiceNames?.containsAll(names) != true) return null
    return PairKey(kind, names)
}

/**
 * 오답노트에 든 짝. 많이 헷갈린 것이 앞이고, 같으면 최근에 헷갈린 것이 앞이다. 짝을 연습하다 틀린 것은 세지 않는다.
 */
fun confusedPairsOf(
    wrongAnswers: List<WrongAnswer>,
    passedTrainings: List<PassedTraining>,
    timeZone: TimeZone,
): List<ConfusedPair> = pairHistoriesOf(wrongAnswers, passedTrainings, timeZone)
    .mapNotNull { it.current }
    .sortedWith(MOST_CONFUSED_FIRST)

/** 오답노트에 든 짝과, 짝마다 최근에 답한 것. 짝의 차례는 [confusedPairsOf] 와 같다. */
internal fun wrongAnswerNoteOf(
    wrongAnswers: List<WrongAnswer>,
    passedTrainings: List<PassedTraining>,
    choiceAnswers: List<ChoiceAnswer>,
    today: LocalDate,
    timeZone: TimeZone,
): WrongAnswerNote {
    val histories = pairHistoriesOf(wrongAnswers, passedTrainings, timeZone)
    val answersByKind = choiceAnswers.sortedBy { it.answeredAtMillis }.groupBy { it.kind }
    val pairs = histories.mapNotNull { history ->
        val pair = history.current ?: return@mapNotNull null
        val answers = answersByKind[pair.lesson.questions.soundKind].orEmpty().filter { it.answer in pair.choices }
        NotedPair(pair, recentAnswers = answers.takeLast(RECENT_ANSWER_COUNT), isSolvedToday = today in history.solvedDays)
    }
    return WrongAnswerNote(
        pairs = pairs.sortedWith(compareBy(MOST_CONFUSED_FIRST) { it.pair }),
        solvedPairCount = histories.count { it.current == null },
    )
}

/** 짝이 오답노트에서 빠진 횟수. 빠진 뒤에 다시 헷갈려 또 빠진 것도 센다. */
internal fun solvedPairCountOf(wrongAnswers: List<WrongAnswer>, passedTrainings: List<PassedTraining>, timeZone: TimeZone): Int =
    pairHistoriesOf(wrongAnswers, passedTrainings, timeZone).sumOf { it.solvedCount }

/** 짝 하나의 지금까지. 지금 오답노트에 없으면 [current] 가 null 이다. [solvedDays] 는 마지막으로 헷갈린 뒤에 맞힌 날이다. */
private data class PairHistory(val current: ConfusedPair?, val solvedCount: Int, val solvedDays: Set<LocalDate>)

private fun pairHistoriesOf(
    wrongAnswers: List<WrongAnswer>,
    passedTrainings: List<PassedTraining>,
    timeZone: TimeZone,
): List<PairHistory> {
    val misses = wrongAnswers
        .filter { it.mode != EarTrainingMode.CONFUSED_PAIR }
        .groupBy { it.lesson.pairKeyOf(setOf(it.answer, it.chosen)) }
    val solved = passedTrainings.groupBy { passed ->
        (passed.task as? TrainingTask.Pair)?.let { it.lesson.pairKeyOf(it.choices.toSet()) }
    }
    return misses.mapNotNull { (key, missed) -> key?.let { pairHistoryOf(missed, solved[key].orEmpty(), timeZone) } }
}

/** 맞힌 날이 차면 빠지고, 다시 틀리면 맞힌 날을 처음부터 센다. */
private fun pairHistoryOf(missed: List<WrongAnswer>, solved: List<PassedTraining>, timeZone: TimeZone): PairHistory {
    val counted = mutableListOf<WrongAnswer>()
    val solvedDays = mutableSetOf<LocalDate>()
    var solvedCount = 0
    val timeline = missed.map { it.answeredAtMillis to it } + solved.map { it.passedAtMillis to null }
    timeline.sortedBy { it.first }.forEach { (atMillis, miss) ->
        if (miss != null) {
            counted += miss
            solvedDays.clear()
        } else {
            solvedDays += dateOf(atMillis, timeZone)
            if (solvedDays.size >= DAYS_TO_SOLVE_PAIR && counted.isNotEmpty()) {
                counted.clear()
                solvedCount++
            }
        }
    }
    val current = counted.lastOrNull()?.let { last ->
        ConfusedPair(
            lesson = last.lesson,
            choices = last.lesson.questions.choiceNames.orEmpty().filter { it == last.answer || it == last.chosen },
            missCounts = counted.groupingBy { it.answer }.eachCount(),
            solvedDayCount = solvedDays.size,
            lastMissedAtMillis = last.answeredAtMillis,
        )
    }
    return PairHistory(current, solvedCount, solvedDays)
}
