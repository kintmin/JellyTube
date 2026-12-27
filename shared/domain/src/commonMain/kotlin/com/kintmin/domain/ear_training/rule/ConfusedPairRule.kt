package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.ArcadeGame
import com.kintmin.domain.ear_training.model.ConfusedPair
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarTrainingMode
import com.kintmin.domain.ear_training.model.LessonQuestions
import com.kintmin.domain.ear_training.model.PassedTraining
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.ear_training.model.TrainingTask
import com.kintmin.domain.ear_training.model.WrongAnswer
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

/** 헷갈린 짝이 오답노트에서 빠지려면 맞혀야 하는 날의 수. */
const val DAYS_TO_SOLVE_PAIR = 3

/** 과가 달라도 같은 두 소리면 같다. */
private data class PairKey(val game: ArcadeGame, val tonality: Tonality?, val names: Set<String>)

/** 두 소리를 견줄 수 없는 답이면 null 이다. */
private fun EarLesson.pairKeyOf(names: Set<String>): PairKey? {
    // 멜로디에 맞는 화음의 보기는 첫째와 둘째라는 자리일 뿐, 문제마다 다른 화음이다.
    val game = questions.game?.takeIf { it != ArcadeGame.MELODY_CHORD } ?: return null
    if (names.size != 2 || questions.choiceNames?.containsAll(names) != true) return null
    return PairKey(game, (questions as? LessonQuestions.Pitches)?.tonality, names)
}

/**
 * 오답노트에 든 짝. 많이 헷갈린 것이 앞이고, 같으면 최근에 헷갈린 것이 앞이다. 짝을 연습하다 틀린 것은 세지 않는다.
 */
fun confusedPairsOf(
    wrongAnswers: List<WrongAnswer>,
    passedTrainings: List<PassedTraining>,
    timeZone: TimeZone,
): List<ConfusedPair> {
    val misses = wrongAnswers
        .filter { it.mode != EarTrainingMode.CONFUSED_PAIR }
        .groupBy { it.lesson.pairKeyOf(setOf(it.answer, it.chosen)) }
    val solved = passedTrainings.groupBy { passed ->
        (passed.task as? TrainingTask.Pair)?.let { it.lesson.pairKeyOf(it.choices.toSet()) }
    }
    return misses.mapNotNull { (key, missed) -> key?.let { confusedPairOf(missed, solved[key].orEmpty(), timeZone) } }
        .sortedWith(compareByDescending<ConfusedPair> { it.missCounts.values.sum() }.thenByDescending { it.lastMissedAtMillis })
}

/** 맞힌 날이 차면 빠지고, 다시 틀리면 맞힌 날을 처음부터 센다. */
private fun confusedPairOf(missed: List<WrongAnswer>, solved: List<PassedTraining>, timeZone: TimeZone): ConfusedPair? {
    val counted = mutableListOf<WrongAnswer>()
    val solvedDays = mutableSetOf<LocalDate>()
    val timeline = missed.map { it.answeredAtMillis to it } + solved.map { it.passedAtMillis to null }
    timeline.sortedBy { it.first }.forEach { (atMillis, miss) ->
        if (miss != null) {
            counted += miss
            solvedDays.clear()
        } else {
            solvedDays += dateOf(atMillis, timeZone)
            if (solvedDays.size >= DAYS_TO_SOLVE_PAIR) counted.clear()
        }
    }
    val last = counted.lastOrNull() ?: return null
    return ConfusedPair(
        lesson = last.lesson,
        choices = last.lesson.questions.choiceNames.orEmpty().filter { it == last.answer || it == last.chosen },
        missCounts = counted.groupingBy { it.answer }.eachCount(),
        solvedDayCount = solvedDays.size,
        lastMissedAtMillis = last.answeredAtMillis,
    )
}
