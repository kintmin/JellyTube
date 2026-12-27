package com.kintmin.presentation.ui.ear_training.melody_dictation_test

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.MelodyDictationQuestion.Companion.CELLS_PER_BAR
import com.kintmin.domain.ear_training.model.MelodyDictationQuestion.Companion.STEPS
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.ear_training.rule.sound
import com.kintmin.domain.ear_training.rule.soundFromTonic
import com.kintmin.domain.ear_training.rule.soundOfComparison
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.presentation.port.playback.MelodyPlayer
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.ui.ear_training.common.AnswerMark
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MelodyDictationTestViewModelTest {

    private var playedScore: MelodyScore? = null
    private val melodyPlayer = mockk<MelodyPlayer>(relaxed = true) {
        every { isPlaying } answers { playedScore != null }
        every { currentPositionMs } returns 0
        every { play(any(), any(), any()) } answers { playedScore = firstArg() }
        every { pause() } answers { playedScore = null }
    }
    private val viewModel by lazy { MelodyDictationTestViewModel(melodyPlayer, mockk<PlaybackController>(relaxed = true)) }
    private val state get() = viewModel.uiState.value

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    /** 앞의 확인에서 바로 이어 누르면 두 번 누른 것으로 걸러진다. */
    private fun proceed() {
        Thread.sleep(MelodyDictationTestIntent.OnClickProceed.throttleWindow.inWholeMilliseconds + 20)
        viewModel.sendIntent(MelodyDictationTestIntent.OnClickProceed)
    }

    private fun start(level: EarTestLevel) {
        viewModel.sendIntent(MelodyDictationTestIntent.OnSelectLevel(level))
        proceed()
    }

    private fun tap(cell: Int, step: Int) = viewModel.sendIntent(MelodyDictationTestIntent.OnTapCell(cell, step))
    private fun place(cell: Int, step: Int?) = viewModel.sendIntent(MelodyDictationTestIntent.OnPlaceNote(cell, step))
    private fun placeAnswer() = state.question.answer.forEach { (cell, step) -> place(cell, step) }
    private fun otherStep(step: Int) = STEPS.first { it != step }

    @Test
    fun `장조와 단조는 시작하기 전에만 바뀌고 난이도를 바꿔도 그대로다`() {
        viewModel.sendIntent(MelodyDictationTestIntent.OnSelectTonality(Tonality.MINOR))
        viewModel.sendIntent(MelodyDictationTestIntent.OnSelectLevel(EarTestLevel.ADVANCED))
        assertEquals(Tonality.MINOR to EarTestLevel.ADVANCED, state.question.tonality to state.level)

        proceed()
        viewModel.sendIntent(MelodyDictationTestIntent.OnSelectTonality(Tonality.MAJOR))
        assertEquals(Tonality.MINOR, state.question.tonality)
    }

    @Test
    fun `한 칸에는 음이 하나뿐이라 다른 줄을 누르면 옮겨 가고 같은 음을 다시 누르면 지워진다`() {
        start(EarTestLevel.INTERMEDIATE)

        tap(3, 2)
        tap(3, 5)
        assertEquals(mapOf(3 to 5), state.chosen)
        tap(3, 5)
        assertEquals(emptyMap<Int, Int>(), state.chosen)
    }

    @Test
    fun `누른 채 옮기다 원래 음으로 돌아와 떼면 지워지지 않는다`() {
        start(EarTestLevel.INTERMEDIATE)
        tap(3, 2)

        place(3, 2)

        assertEquals(mapOf(3 to 2), state.chosen)
    }

    @Test
    fun `초급은 첫 음이 놓여 있고 바꿀 수 없으며 음이 시작하지 않는 칸에는 찍히지 않고 다 찍어야 채점한다`() {
        start(EarTestLevel.BEGINNER)
        val question = state.question
        val (givenCell, givenStep) = question.given.entries.single()
        val closedCell = (0 until question.cellCount).first { it !in question.answer }

        tap(givenCell, givenStep)
        tap(closedCell, 0)
        assertEquals(question.given, state.chosen)

        val asked = question.answer - givenCell
        asked.entries.drop(1).forEach { (cell, step) -> place(cell, step) }
        proceed()
        assertEquals(Phase.ANSWERING, state.phase)

        asked.entries.first().let { (cell, step) -> place(cell, step) }
        proceed()
        assertEquals(Phase.GRADED, state.phase)
        assertTrue(state.isCorrect)
    }

    @Test
    fun `두 마디 가운데 하나라도 비어 있으면 채점하지 않고 다음 문제는 첫 마디부터 보여 준다`() {
        start(EarTestLevel.ADVANCED)
        state.question.answer.filterKeys { it < CELLS_PER_BAR }.forEach { (cell, step) -> place(cell, step) }
        proceed()
        assertEquals(Phase.ANSWERING, state.phase)

        viewModel.sendIntent(MelodyDictationTestIntent.OnSelectBar(1))
        tap(CELLS_PER_BAR, 0)
        proceed()
        assertEquals(Phase.GRADED, state.phase)

        proceed()
        assertEquals(0, state.bar)
        assertEquals(emptyMap<Int, Int>(), state.chosen)
    }

    @Test
    fun `박자와 음높이를 나눠 세고 틀리면 찍은 멜로디와 정답을 이어 들려준다`() {
        start(EarTestLevel.INTERMEDIATE)
        val question = state.question
        assertEquals(question.soundFromTonic.score, playedScore)
        val (hit, wrongPitch, missed) = question.answer.entries.toList()
        val extraCell = (0 until question.cellCount).first { it !in question.answer }
        place(hit.key, hit.value)
        place(wrongPitch.key, otherStep(wrongPitch.value))
        place(extraCell, 0)
        proceed()

        assertFalse(state.isCorrect)
        assertEquals(listOf(2, 1, 1), listOf(state.rhythmHitCount, state.pitchHitCount, state.extraCount))
        assertEquals(AnswerMark.HIT, state.markOf(hit.key, hit.value))
        assertEquals(AnswerMark.WRONG, state.markOf(wrongPitch.key, otherStep(wrongPitch.value)))
        assertEquals(AnswerMark.MISSED, state.markOf(wrongPitch.key, wrongPitch.value))
        assertEquals(AnswerMark.MISSED, state.markOf(missed.key, missed.value))
        assertEquals(AnswerMark.WRONG, state.markOf(extraCell, 0))
        assertEquals(question.soundOfComparison(state.chosen).score, playedScore)
    }

    @Test
    fun `초급에서 알려 준 첫 음은 맞힌 수에 들지 않는다`() {
        start(EarTestLevel.BEGINNER)
        val asked = state.question.answer - state.question.given.keys
        asked.forEach { (cell, step) -> place(cell, otherStep(step)) }
        proceed()

        assertEquals(asked.size, state.askedCount)
        assertEquals(0, state.pitchHitCount)
    }

    @Test
    fun `모두 맞아야 정답으로 세고 채점한 뒤에는 바꿀 수 없다`() {
        start(EarTestLevel.INTERMEDIATE)
        placeAnswer()
        proceed()
        assertEquals(1, state.correctCount)
        assertEquals(state.question.sound.score, playedScore)
        val (cell, step) = state.question.answer.entries.first()
        tap(cell, step)
        assertEquals(state.question.answer, state.chosen)

        proceed()
        placeAnswer()
        val (nextCell, nextStep) = state.question.answer.entries.first()
        place(nextCell, otherStep(nextStep))
        proceed()
        assertEquals(1, state.correctCount)
    }

    @Test
    fun `시작하기 전에는 박자와 첫 음이 보이지 않는다`() {
        val question = state.question
        (0 until question.cellCount).forEach { cell ->
            assertFalse(state.isClosed(cell))
            assertTrue(STEPS.all { state.markOf(cell, it) == AnswerMark.IDLE })
        }
    }
}
