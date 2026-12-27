package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.AnsweredSession
import com.kintmin.domain.ear_training.model.PracticeStreak
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

/** 판을 시작한 날을 연습한 날로 친다. */
internal fun practiceStreakOf(sessions: List<AnsweredSession>, today: LocalDate, timeZone: TimeZone): PracticeStreak {
    val days = sessions.map { dateOf(it.startedAtMillis, timeZone).toEpochDays() }.distinct().sorted()
    // 하루씩 이어진 날들은 날짜에서 차례를 뺀 값이 같다.
    val runLengths = days.withIndex().groupBy { (index, day) -> day - index }.values.map { it.size }
    val todayDay = today.toEpochDays()
    val isAlive = days.isNotEmpty() && days.last() >= todayDay - 1
    return PracticeStreak(
        days = if (isAlive) runLengths.last() else 0,
        longestDays = runLengths.maxOrNull() ?: 0,
        isTodayDone = todayDay in days,
    )
}
