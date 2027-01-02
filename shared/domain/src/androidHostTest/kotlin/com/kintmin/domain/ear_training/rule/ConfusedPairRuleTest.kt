package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.ChoiceAnswer
import com.kintmin.domain.ear_training.model.ConfusedPair
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarTrainingMode
import com.kintmin.domain.ear_training.model.PassedTraining
import com.kintmin.domain.ear_training.model.SoundKind
import com.kintmin.domain.ear_training.model.TrainingTask
import com.kintmin.domain.ear_training.model.WrongAnswer
import com.kintmin.domain.ear_training.model.WrongAnswerNote
import kotlin.time.Duration.Companion.days
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

class ConfusedPairRuleTest {

    private val thirds = listOf("MINOR_THIRD", "MAJOR_THIRD")

    private fun wrong(
        day: Int,
        answer: String,
        chosen: String,
        lesson: EarLesson = EarLesson.INTERVAL_THIRD,
        mode: EarTrainingMode = EarTrainingMode.LESSON,
    ) = WrongAnswer(day.days.inWholeMilliseconds, mode, lesson, answer, chosen)

    private fun solved(day: Int, choices: List<String> = thirds, lesson: EarLesson = EarLesson.INTERVAL_THIRD) =
        PassedTraining(day.days.inWholeMilliseconds + 1, TrainingTask.Pair(lesson, choices))

    private fun pairsOf(wrongAnswers: List<WrongAnswer>, solved: List<PassedTraining> = emptyList()): List<ConfusedPair> =
        confusedPairsOf(wrongAnswers, solved, TimeZone.UTC)

    @Test
    fun `어느 쪽을 듣고 틀렸든 한 짝으로 모으고 들은 쪽마다 따로 센다`() {
        val pair = pairsOf(
            listOf(
                wrong(1, "MAJOR_THIRD", "MINOR_THIRD"),
                wrong(1, "MINOR_THIRD", "MAJOR_THIRD"),
                wrong(2, "MAJOR_THIRD", "MINOR_THIRD"),
            ),
        ).single()

        assertEquals(thirds, pair.choices)
        assertEquals(mapOf("MAJOR_THIRD" to 2, "MINOR_THIRD" to 1), pair.missCounts)
    }

    @Test
    fun `다른 과나 아케이드에서 헷갈린 것도 같은 소리면 한 짝이고 마지막에 헷갈린 과로 연습한다`() {
        val pairs = pairsOf(
            listOf(
                wrong(1, "MAJOR_THIRD", "MINOR_THIRD"),
                wrong(2, "MAJOR_THIRD", "MINOR_THIRD", EarLesson.INTERVAL_TOGETHER),
                wrong(1, "AUTHENTIC", "PLAGAL", EarLesson.THREE_CHORDS, EarTrainingMode.ARCADE_MIX),
                wrong(2, "PLAGAL", "AUTHENTIC", EarLesson.CADENCE_PLAGAL),
            ),
        )

        assertEquals(setOf(EarLesson.INTERVAL_TOGETHER, EarLesson.CADENCE_PLAGAL), pairs.map { it.lesson }.toSet())
        assertEquals(listOf(2, 2), pairs.map { it.missCounts.values.sum() })
    }

    @Test
    fun `짝을 연습하다 틀린 것을 빼면 어디서 틀렸든 모은다`() {
        val collected = EarTrainingMode.entries.filter { mode ->
            pairsOf(listOf(wrong(1, "MAJOR_THIRD", "MINOR_THIRD", mode = mode))).isNotEmpty()
        }

        assertEquals(EarTrainingMode.entries - EarTrainingMode.CONFUSED_PAIR, collected)
    }

    @Test
    fun `장조와 단조에서 헷갈린 음은 이름이 같아도 다른 짝이다`() {
        val pairs = pairsOf(listOf(wrong(1, "0", "4", EarLesson.DEGREE_MAJOR), wrong(1, "0", "4", EarLesson.DEGREE_MINOR)))

        assertEquals(setOf(EarLesson.DEGREE_MAJOR, EarLesson.DEGREE_MINOR), pairs.map { it.lesson }.toSet())
    }

    @Test
    fun `두 소리로 견줄 수 없는 답은 모으지 않는다`() {
        val wrongAnswers = listOf(
            wrong(1, "FIRST_CHORD", "SECOND_CHORD", EarLesson.MELODY_OVER_CHORD),
            wrong(1, "0 4 7", "0 4 9", EarLesson.DEGREE_CHORD),
            wrong(1, "ONE FOUR FIVE ONE", "ONE FIVE FIVE ONE", EarLesson.PROGRESSION_PRIMARY),
            wrong(1, "0:60 2:62", "0:60 2:64", EarLesson.DICTATION_STEP),
            wrong(1, "MAJOR_THIRD", "없어진 보기", EarLesson.INTERVAL_THIRD),
        )

        assertEquals(emptyList<ConfusedPair>(), pairsOf(wrongAnswers))
    }

    @Test
    fun `서로 다른 날 정한 만큼 맞히면 빠지고 하루에 여러 번 맞힌 것은 한 번이다`() {
        val wrongAnswers = listOf(wrong(0, "MAJOR_THIRD", "MINOR_THIRD"))
        val days = (1..DAYS_TO_SOLVE_PAIR).toList()

        assertEquals(1, pairsOf(wrongAnswers, List(DAYS_TO_SOLVE_PAIR) { solved(day = 1) }).single().solvedDayCount)
        assertEquals(DAYS_TO_SOLVE_PAIR - 1, pairsOf(wrongAnswers, days.dropLast(1).map { solved(it) }).single().solvedDayCount)
        assertEquals(emptyList<ConfusedPair>(), pairsOf(wrongAnswers, days.map { solved(it) }))
    }

    @Test
    fun `다시 헷갈리면 맞힌 날을 처음부터 세고, 빠진 뒤에 헷갈리면 횟수도 처음부터 센다`() {
        val days = (1..DAYS_TO_SOLVE_PAIR).toList()
        val first = wrong(0, "MAJOR_THIRD", "MINOR_THIRD")
        val again = wrong(DAYS_TO_SOLVE_PAIR + 1, "MAJOR_THIRD", "MINOR_THIRD")

        val unsolved = pairsOf(listOf(first, again), listOf(solved(1))).single()
        val solvedBefore = pairsOf(listOf(first, again), days.map { solved(it) }).single()

        assertEquals(listOf(2, 0), listOf(unsolved.missCounts.values.sum(), unsolved.solvedDayCount))
        assertEquals(listOf(1, 0), listOf(solvedBefore.missCounts.values.sum(), solvedBefore.solvedDayCount))
    }

    @Test
    fun `오답노트에서 뺀 짝은 빠진 때마다 한 번씩 센다`() {
        val days = (1..DAYS_TO_SOLVE_PAIR).toList()
        val first = wrong(0, "MAJOR_THIRD", "MINOR_THIRD")
        val again = wrong(20, "MAJOR_THIRD", "MINOR_THIRD")
        val solvedOnce = days.map { solved(it) }
        fun countOf(wrongAnswers: List<WrongAnswer>, solved: List<PassedTraining>) = solvedPairCountOf(wrongAnswers, solved, TimeZone.UTC)

        assertEquals(0, countOf(listOf(first), solvedOnce.drop(1)))
        assertEquals(1, countOf(listOf(first), solvedOnce + solved(9)))
        assertEquals(1, countOf(listOf(first, again), solvedOnce))
        assertEquals(2, countOf(listOf(first, again), solvedOnce + days.map { solved(20 + it) }))
    }

    @Test
    fun `짝을 연습하다 틀린 것은 횟수에도 맞힌 날에도 영향을 주지 않는다`() {
        val wrongAnswers = listOf(wrong(0, "MAJOR_THIRD", "MINOR_THIRD"))
        val practiced = wrong(2, "MAJOR_THIRD", "MINOR_THIRD", mode = EarTrainingMode.CONFUSED_PAIR)

        assertEquals(pairsOf(wrongAnswers, listOf(solved(1))), pairsOf(wrongAnswers + practiced, listOf(solved(1))))
    }

    private fun noteOf(
        wrongAnswers: List<WrongAnswer>,
        solved: List<PassedTraining> = emptyList(),
        answers: List<ChoiceAnswer> = emptyList(),
        today: Int = 0,
    ): WrongAnswerNote =
        wrongAnswerNoteOf(wrongAnswers, solved, answers, dateOf(today.days.inWholeMilliseconds, TimeZone.UTC), TimeZone.UTC)

    @Test
    fun `짝마다 두 소리 가운데 하나를 듣고 답한 것을 최근의 것만 오래된 차례로 돌아본다`() {
        fun answer(at: Int, heard: String, chosen: String, kind: SoundKind = SoundKind.INTERVAL) =
            ChoiceAnswer(at.toLong(), kind, heard, chosen, elapsedMillis = 0)

        val old = answer(at = 0, heard = "MAJOR_THIRD", chosen = "MINOR_THIRD")
        val recent = List(RECENT_ANSWER_COUNT) { answer(at = it + 1, heard = thirds[it % 2], chosen = "PERFECT_FIFTH") }
        val others = listOf(answer(at = 99, heard = "PERFECT_FIFTH", chosen = "MAJOR_THIRD"), answer(at = 99, heard = "MAJOR_THIRD", chosen = "MAJOR_THIRD", SoundKind.CHORD_KIND))

        val note = noteOf(listOf(wrong(0, "MAJOR_THIRD", "MINOR_THIRD")), answers = (recent + old + others).shuffled())

        assertEquals(recent, note.pairs.single().recentAnswers)
    }

    @Test
    fun `오늘 맞혔어도 그 뒤에 다시 헷갈리면 오늘 맞힌 것으로 보지 않는다`() {
        val missed = wrong(0, "MAJOR_THIRD", "MINOR_THIRD")
        val missedAgain = missed.copy(answeredAtMillis = solved(5).passedAtMillis + 1)

        assertEquals(true, noteOf(listOf(missed), listOf(solved(5)), today = 5).pairs.single().isSolvedToday)
        assertEquals(false, noteOf(listOf(missed), listOf(solved(4)), today = 5).pairs.single().isSolvedToday)
        assertEquals(false, noteOf(listOf(missed, missedAgain), listOf(solved(5)), today = 5).pairs.single().isSolvedToday)
    }

    @Test
    fun `지금 빠져 있는 짝만 뺀 것으로 센다`() {
        val solved = (1..DAYS_TO_SOLVE_PAIR).map { solved(it) }
        val missed = listOf(wrong(0, "MAJOR_THIRD", "MINOR_THIRD"), wrong(0, "MAJOR", "MINOR", EarLesson.CHORD_TRIAD))

        val note = noteOf(missed, solved)
        val returned = noteOf(missed + wrong(20, "MAJOR_THIRD", "MINOR_THIRD"), solved)

        assertEquals(listOf(1, 1), listOf(note.pairs.size, note.solvedPairCount))
        assertEquals("다시 헷갈렸다", listOf(2, 0), listOf(returned.pairs.size, returned.solvedPairCount))
    }

    @Test
    fun `많이 헷갈린 짝이 먼저이고 같으면 최근에 헷갈린 짝이 먼저다`() {
        val pairs = pairsOf(
            listOf(
                wrong(1, "MAJOR", "MINOR", EarLesson.CHORD_TRIAD),
                wrong(2, "MAJOR_THIRD", "MINOR_THIRD"),
                wrong(3, "THREE", "FOUR", EarLesson.METER_THREE_FOUR),
                wrong(4, "MAJOR_THIRD", "MINOR_THIRD"),
            ),
        )

        assertEquals(listOf(EarLesson.INTERVAL_THIRD, EarLesson.METER_THREE_FOUR, EarLesson.CHORD_TRIAD), pairs.map { it.lesson })
    }
}
