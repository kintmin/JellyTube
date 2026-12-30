package com.kintmin.presentation.ui.ear_training.common.question

import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.MelodyDictationQuestion.Companion.CELLS_PER_BAR
import com.kintmin.domain.ear_training.model.MelodyDictationQuestion.Companion.STEPS
import com.kintmin.domain.ear_training.model.RhythmHit
import com.kintmin.domain.ear_training.rule.bassLineKeys
import com.kintmin.domain.ear_training.rule.keysIn
import com.kintmin.domain.ear_training.rule.soundOfComparison
import com.kintmin.presentation.ui.ear_training.common.AnswerMark
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.melody_dictation_test.MelodyDictationTestIntent
import com.kintmin.presentation.ui.ear_training.melody_dictation_test.MelodyDictationTestIntent.OnPlaceNote
import com.kintmin.presentation.ui.ear_training.melody_dictation_test.MelodyDictationTestIntent.OnSelectBar
import com.kintmin.presentation.ui.ear_training.melody_dictation_test.MelodyDictationTestIntent.OnTapCell
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 트레이닝과 시험, 직접 만든 연습이 함께 쓰는, 누른 것이 답이 되는 규칙. */
class AskedQuestionAnswerTest {

    private fun asking(lesson: EarLesson) = nextAskedQuestion(lesson.questions, previous = null).updated(phase = Phase.ANSWERING)

    private fun AskedQuestion.after(vararg answers: AnswerIntent): AskedQuestion = answers.fold(this) { asked, it -> asked.answeredWith(it) }

    private fun AskedQuestion.edited(vararg edits: MelodyDictationTestIntent) =
        after(*edits.map(AnswerIntent::OnEditMelody).toTypedArray()) as AskedQuestion.Dictation

    private fun AskedQuestion.pressed(keys: Collection<Int>) = after(*keys.map(AnswerIntent::OnClickKey).toTypedArray())

    private val AskedQuestion.canGrade get() = state.canProceed

    private fun otherStep(step: Int) = STEPS.first { it != step }

    @Test
    fun `한 음은 새로 누른 것으로 바뀌고 화음은 정해진 수까지만 골라지며 나오지 않는 건반은 고를 수 없다`() {
        val note = asking(EarLesson.DEGREE_MAJOR).pressed(listOf(0, 2)) as AskedQuestion.Pitch
        assertEquals(setOf(2), note.state.chosenKeys)

        val excluded = (0..11) - note.state.test.keysIn(note.state.question.tonality)
        assertEquals(note, note.pressed(excluded))

        val chord = asking(EarLesson.DEGREE_CHORD).pressed(listOf(0, 2))
        assertFalse("덜 골랐다", chord.canGrade)
        assertEquals(setOf(0, 2, 4), (chord.pressed(listOf(4, 5)) as AskedQuestion.Pitch).state.chosenKeys)
        assertEquals(setOf(2, 4, 5), (chord.pressed(listOf(4, 0, 5)) as AskedQuestion.Pitch).state.chosenKeys)
    }

    @Test
    fun `베이스는 누른 차례대로 칸이 차고 비운 칸부터 다시 차며 다 차야 채점한다`() {
        val asked = asking(EarLesson.BASS_LINE)
        val (one, other) = (asked as AskedQuestion.BassLine).state.question.tonality.bassLineKeys.toList()

        val filled = asked.pressed(listOf(one, one, other, other, one))
        assertEquals(listOf(one, one, other, other), (filled as AskedQuestion.BassLine).state.chosenKeys)
        assertTrue(filled.canGrade)

        val emptied = filled.after(AnswerIntent.OnClickSlot(1))
        assertFalse(emptied.canGrade)
        assertEquals(listOf(one, other, other, other), (emptied.pressed(listOf(other)) as AskedQuestion.BassLine).state.chosenKeys)
    }

    @Test
    fun `베이스에 나오지 않는 건반은 칸을 채우지 않는다`() {
        val asked = asking(EarLesson.BASS_LINE)
        val excluded = (0..11) - (asked as AskedQuestion.BassLine).state.question.tonality.bassLineKeys

        assertEquals(asked, asked.pressed(excluded))
    }

    @Test
    fun `진행은 누른 차례대로 칸이 차고 비운 칸부터 다시 차며 차례까지 맞아야 정답이다`() {
        val asked = asking(EarLesson.PROGRESSION_PRIMARY) as AskedQuestion.Progression
        val answer = asked.state.question.answer
        val pressed = asked.after(*answer.map(AnswerIntent::OnClickChord).toTypedArray())
        assertTrue(pressed.state.isCorrect && pressed.canGrade)

        val other = asked.choices.first { it != answer[1] }
        val changed = pressed.after(AnswerIntent.OnClickSlot(1), AnswerIntent.OnClickChord(other))
        assertFalse(changed.state.isCorrect)
        assertEquals(listOf(answer[0], other, answer[2], answer[3]), (changed as AskedQuestion.Progression).state.chosenChords)
    }

    @Test
    fun `리듬의 칸은 다시 누르면 비고 하나도 없으면 채점하지 않으며 놓친 칸과 잘못 채운 칸을 가린다`() {
        val asked = asking(EarLesson.RHYTHM_EIGHTH) as AskedQuestion.Rhythm
        val answer = asked.state.question.answer
        val hit = answer.first()
        val wrong = (0 until asked.state.question.cellCount).map { RhythmHit(hit.line, it) }.first { it !in answer }
        assertFalse(asked.after(AnswerIntent.OnClickCell(hit), AnswerIntent.OnClickCell(hit)).canGrade)

        val graded = asked.after(AnswerIntent.OnClickCell(hit), AnswerIntent.OnClickCell(wrong)).updated(phase = Phase.GRADED)
        val state = (graded as AskedQuestion.Rhythm).state
        assertEquals(AnswerMark.HIT, state.markOf(hit))
        assertEquals(AnswerMark.WRONG, state.markOf(wrong))
        assertEquals(setOf(AnswerMark.MISSED), (answer - hit).map(state::markOf).toSet())
        assertEquals(state.question.soundOfComparison(setOf(hit, wrong)), graded.soundOf(EarTestPart.SOLUTION))
    }

    @Test
    fun `멜로디는 한 칸에 음이 하나뿐이라 다른 줄을 누르면 옮겨 가고 같은 음을 다시 누르면 지워진다`() {
        val moved = asking(EarLesson.DICTATION_LEAP).edited(OnTapCell(3, 2), OnTapCell(3, 5))
        assertEquals(mapOf(3 to 5), moved.state.chosen)

        assertEquals(emptyMap<Int, Int>(), moved.edited(OnTapCell(3, 5)).state.chosen)
        assertEquals("누른 채 옮기다 원래 음에서 떼면 그대로다", mapOf(3 to 5), moved.edited(OnPlaceNote(3, 5)).state.chosen)
    }

    @Test
    fun `박자를 알려 준 멜로디는 첫 음을 바꿀 수 없고 음이 시작하지 않는 칸에는 찍히지 않으며 다 찍어야 채점한다`() {
        val asked = asking(EarLesson.DICTATION_STEP) as AskedQuestion.Dictation
        val question = asked.state.question
        val (givenCell, givenStep) = question.given.entries.single()
        val closedCell = (0 until question.cellCount).first { it !in question.answer }
        assertEquals(question.given, asked.edited(OnTapCell(givenCell, givenStep), OnTapCell(closedCell, 0)).state.chosen)

        val edits = (question.answer - givenCell).map { (cell, step) -> OnPlaceNote(cell, step) }
        val last = asked.edited(*edits.drop(1).toTypedArray())
        assertFalse(last.canGrade)
        val placed = last.edited(edits.first())
        assertTrue(placed.canGrade && placed.state.isCorrect)

        val wrong = asked.edited(*edits.map { OnPlaceNote(it.cell, otherStep(it.step!!)) }.toTypedArray())
        assertEquals("알려 준 첫 음은 세지 않는다", edits.size to 0, wrong.state.askedCount to wrong.state.pitchHitCount)
    }

    @Test
    fun `멜로디를 듣기 전에는 알려 줄 박자와 첫 음이 보이지 않는다`() {
        val state = (nextAskedQuestion(EarLesson.DICTATION_STEP.questions, previous = null) as AskedQuestion.Dictation).state

        (0 until state.question.cellCount).forEach { cell ->
            assertFalse(state.isClosed(cell))
            assertTrue(STEPS.all { state.markOf(cell, it) == AnswerMark.IDLE })
        }
    }

    @Test
    fun `두 마디 가운데 하나라도 비어 있으면 채점하지 않는다`() {
        val asked = asking(EarLesson.DICTATION_TWO_BARS) as AskedQuestion.Dictation
        val firstBar = asked.state.question.answer.filterKeys { it < CELLS_PER_BAR }.map { (cell, step) -> OnPlaceNote(cell, step) }

        val half = asked.edited(*firstBar.toTypedArray())
        assertFalse(half.canGrade)
        assertTrue(half.edited(OnSelectBar(1), OnTapCell(CELLS_PER_BAR, 0)).canGrade)
    }

    @Test
    fun `멜로디는 박자와 음높이를 나눠 세고 칸마다 무엇이 틀렸는지 가린다`() {
        val asked = asking(EarLesson.DICTATION_LEAP) as AskedQuestion.Dictation
        val answer = asked.state.question.answer
        val (hit, wrongPitch, missed) = answer.entries.toList()
        val extraCell = (0 until asked.state.question.cellCount).first { it !in answer }

        val graded = asked
            .edited(OnPlaceNote(hit.key, hit.value), OnPlaceNote(wrongPitch.key, otherStep(wrongPitch.value)), OnPlaceNote(extraCell, 0))
            .updated(phase = Phase.GRADED)
        val state = (graded as AskedQuestion.Dictation).state

        assertEquals(listOf(2, 1, 1), listOf(state.rhythmHitCount, state.pitchHitCount, state.extraCount))
        assertEquals(AnswerMark.HIT, state.markOf(hit.key, hit.value))
        assertEquals(AnswerMark.WRONG, state.markOf(wrongPitch.key, otherStep(wrongPitch.value)))
        assertEquals(AnswerMark.MISSED, state.markOf(wrongPitch.key, wrongPitch.value))
        assertEquals(AnswerMark.MISSED, state.markOf(missed.key, missed.value))
        assertEquals(AnswerMark.WRONG, state.markOf(extraCell, 0))
        assertEquals(state.question.soundOfComparison(state.chosen), graded.soundOf(EarTestPart.SOLUTION))
    }
}
