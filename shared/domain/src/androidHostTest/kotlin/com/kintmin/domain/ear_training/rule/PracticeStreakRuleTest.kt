package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.AnsweredSession
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarTrainingMode
import com.kintmin.domain.ear_training.model.PracticeStreak
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.junit.Assert.assertEquals
import org.junit.Test

class PracticeStreakRuleTest {

    private val seoul = TimeZone.of("Asia/Seoul")

    /** 12월 [today] 일에, 12월의 [practicedDays] 에 연습해 온 것. */
    private fun streakOn(today: Int, vararg practicedDays: Int, hour: Int = 12): PracticeStreak {
        val sessions = practicedDays.map { day ->
            val startedAt = LocalDateTime(2026, 12, day, hour, 30).toInstant(seoul)
            AnsweredSession(startedAt.toEpochMilliseconds(), EarTrainingMode.ARCADE_MIX, EarLesson.CHORD_TRIAD, 3, 0)
        }
        return practiceStreakOf(sessions, LocalDate(2026, 12, today), seoul)
    }

    @Test
    fun `하루에 여러 판을 해도 하루이고, 이어진 날만 센다`() {
        assertEquals(PracticeStreak(days = 3, longestDays = 3, isTodayDone = true), streakOn(today = 10, 5, 8, 9, 9, 10, 10))
    }

    @Test
    fun `어제까지 이어 왔으면 오늘 아직 하지 않았어도 끊기지 않는다`() {
        assertEquals(PracticeStreak(days = 2, longestDays = 2, isTodayDone = false), streakOn(today = 10, 8, 9))
    }

    @Test
    fun `하루를 거르면 처음부터 세고, 가장 길게 이어 온 날은 남는다`() {
        assertEquals(PracticeStreak(days = 0, longestDays = 3, isTodayDone = false), streakOn(today = 10, 6, 7, 8))
        assertEquals(PracticeStreak(days = 1, longestDays = 3, isTodayDone = true), streakOn(today = 10, 6, 7, 8, 10))
    }

    @Test
    fun `해 본 적이 없으면 이어 온 날이 없다`() {
        assertEquals(PracticeStreak(days = 0, longestDays = 0, isTodayDone = false), streakOn(today = 10))
    }

    @Test
    fun `자정 바로 뒤에 한 것은 기기의 날짜로 그날 연습한 것이다`() {
        assertEquals(PracticeStreak(days = 2, longestDays = 2, isTodayDone = true), streakOn(today = 10, 9, 10, hour = 0))
    }
}
