package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.common.startOfDayMillis
import com.kintmin.domain.ear_training.model.ChoiceAnswer
import com.kintmin.domain.ear_training.model.EarStatistics
import com.kintmin.domain.ear_training.model.SoundKind
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

class EarStatisticsRuleTest {

    private val saturday = LocalDate(2026, 12, 26)
    private val sunday = LocalDate(2026, 12, 27)

    private fun answer(
        answer: String,
        chosen: String = answer,
        kind: SoundKind = SoundKind.INTERVAL,
        date: LocalDate = sunday,
        elapsedMillis: Long = 1_000,
    ) = ChoiceAnswer(date.startOfDayMillis(TimeZone.UTC), kind, answer, chosen, elapsedMillis)

    private fun statisticsOf(vararg answers: ChoiceAnswer, today: LocalDate = sunday): List<EarStatistics> =
        earStatisticsOf(answers.toList(), today, TimeZone.UTC)

    @Test
    fun `들은 소리마다 무엇을 골랐는지 센다`() {
        val sounds = statisticsOf(
            answer("PERFECT_FIFTH"),
            answer("PERFECT_FOURTH", chosen = "PERFECT_FIFTH"),
            answer("PERFECT_FOURTH", chosen = "PERFECT_FIFTH"),
            answer("PERFECT_FOURTH"),
        ).single().sounds

        assertEquals(listOf("PERFECT_FOURTH", "PERFECT_FIFTH"), sounds.map { it.answer })
        assertEquals(
            listOf(mapOf("PERFECT_FIFTH" to 2, "PERFECT_FOURTH" to 1), mapOf("PERFECT_FIFTH" to 1)),
            sounds.map { it.chosenCounts },
        )
    }

    @Test
    fun `이름이 같아도 종류가 다르면 따로 세고 답한 적이 없는 종류는 없다`() {
        val statistics = statisticsOf(
            answer("0", chosen = "4", kind = SoundKind.MAJOR_DEGREE),
            answer("0", kind = SoundKind.MINOR_DEGREE),
        )

        assertEquals(listOf(SoundKind.MAJOR_DEGREE, SoundKind.MINOR_DEGREE), statistics.map { it.kind })
        assertEquals(listOf(mapOf("4" to 1), mapOf("0" to 1)), statistics.map { it.sounds.single().chosenCounts })
    }

    @Test
    fun `모르는 이름의 답은 세지 않는다`() {
        assertEquals(emptyList<EarStatistics>(), statisticsOf(answer("나중에 생긴 음정"), answer("MAJOR_THIRD", chosen = "나중에 생긴 음정")))
    }

    @Test
    fun `한 번 오래 자리를 비워도 걸린 시간이 늘지 않는다`() {
        fun elapsedOf(vararg elapsed: Long) =
            statisticsOf(*elapsed.map { answer("OCTAVE", elapsedMillis = it) }.toTypedArray()).single().sounds.single().medianElapsedMillis

        assertEquals(elapsedOf(2_000, 1_000, 3_000), elapsedOf(2_000, 1_000, 3_600_000))
    }

    @Test
    fun `주는 일요일에 바뀌고 답하지 않은 주도 빠지지 않는다`() {
        val answers = arrayOf(
            answer("OCTAVE", date = sunday),
            answer("OCTAVE", chosen = "PERFECT_FIFTH", date = saturday),
            answer("OCTAVE", date = statisticsStartOf(sunday)),
        )

        val weeks = statisticsOf(*answers).single().weeks

        assertEquals((STATISTICS_WEEKS - 1 downTo 0).toList(), weeks.map { it.weeksAgo })
        assertEquals(
            mapOf(0 to (1 to 1), 1 to (1 to 0), STATISTICS_WEEKS - 1 to (1 to 1)),
            weeks.filter { it.answerCount > 0 }.associate { it.weeksAgo to (it.answerCount to it.correctCount) },
        )
    }
}
