package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.ChoiceAnswer
import com.kintmin.domain.ear_training.model.EarStatistics
import com.kintmin.domain.ear_training.model.SoundKind
import com.kintmin.domain.ear_training.model.SoundStatistics
import com.kintmin.domain.ear_training.model.WeeklyAnswers
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus

/** 통계가 돌아보는 주의 수. 이번 주도 든다. 오래전에 틀린 것까지 세면 지금 약한 소리가 묻힌다. */
const val STATISTICS_WEEKS = 8

private const val DAYS_PER_WEEK = 7

/** 통계가 돌아보는 첫날. */
internal fun statisticsStartOf(today: LocalDate): LocalDate =
    today.startOfWeek.minus((STATISTICS_WEEKS - 1) * DAYS_PER_WEEK, DateTimeUnit.DAY)

/** 종류마다의 통계. 답한 적이 없는 종류는 없고, 이 앱이 모르는 소리의 답은 세지 않는다. */
internal fun earStatisticsOf(answers: List<ChoiceAnswer>, today: LocalDate, timeZone: TimeZone): List<EarStatistics> {
    val answersByKind = answers.groupBy { it.kind }
    return SoundKind.entries.mapNotNull { kind ->
        val names = kind.questions.choiceNames.orEmpty()
        val known = answersByKind[kind].orEmpty().filter { it.answer in names && it.chosen in names }
        if (known.isEmpty()) return@mapNotNull null
        EarStatistics(kind, soundStatisticsOf(known, names), weeklyAnswersOf(known, today, timeZone))
    }
}

private fun soundStatisticsOf(answers: List<ChoiceAnswer>, names: List<String>): List<SoundStatistics> {
    val answersBySound = answers.groupBy { it.answer }
    return names.mapNotNull { name ->
        val heard = answersBySound[name] ?: return@mapNotNull null
        SoundStatistics(
            answer = name,
            chosenCounts = heard.groupingBy { it.chosen }.eachCount(),
            // 문제를 켜 둔 채 자리를 비운 한 번이 평균을 흔든다.
            medianElapsedMillis = heard.map { it.elapsedMillis }.sorted()[heard.size / 2],
        )
    }
}

private fun weeklyAnswersOf(answers: List<ChoiceAnswer>, today: LocalDate, timeZone: TimeZone): List<WeeklyAnswers> {
    val answersByWeek = answers.groupBy {
        dateOf(it.answeredAtMillis, timeZone).startOfWeek.daysUntil(today.startOfWeek) / DAYS_PER_WEEK
    }
    return (STATISTICS_WEEKS - 1 downTo 0).map { weeksAgo ->
        val inWeek = answersByWeek[weeksAgo].orEmpty()
        WeeklyAnswers(weeksAgo, answerCount = inWeek.size, correctCount = inWeek.count { it.answer == it.chosen })
    }
}

/** 한 주는 일요일에 시작한다. */
private val LocalDate.startOfWeek: LocalDate get() = minus(dayOfWeek.isoDayNumber % DAYS_PER_WEEK, DateTimeUnit.DAY)
