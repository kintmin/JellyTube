package com.kintmin.presentation.ui.ear_training.melody_variation_test

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.MelodyVariation
import com.kintmin.domain.ear_training.rule.motifWith
import com.kintmin.domain.ear_training.rule.soundOf
import com.kintmin.domain.ear_training.rule.soundOfAnswer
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MelodyVariationTestViewModelTest {

    private var playedScore: MelodyScore? = null
    private val melodyPlayer = mockk<MelodyPlayer>(relaxed = true) {
        every { isPlaying } answers { playedScore != null }
        every { currentPositionMs } returns 0
        every { play(any(), any(), any()) } answers { playedScore = firstArg() }
        every { pause() } answers { playedScore = null }
    }
    private val viewModel by lazy { MelodyVariationTestViewModel(melodyPlayer, mockk<PlaybackController>(relaxed = true)) }
    private val state get() = viewModel.uiState.value

    /** 앞의 확인에서 바로 이어 누르면 두 번 누른 것으로 걸러진다. */
    private fun proceed() {
        Thread.sleep(MelodyVariationTestIntent.OnClickProceed.throttleWindow.inWholeMilliseconds + 20)
        viewModel.sendIntent(MelodyVariationTestIntent.OnClickProceed)
    }

    private fun press(answer: MelodyVariation) = viewModel.sendIntent(MelodyVariationTestIntent.OnClickAnswer(answer))

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun select(level: EarTestLevel) = viewModel.sendIntent(MelodyVariationTestIntent.OnSelectLevel(level))

    @Test
    fun `난이도는 시작하기 전에만 바뀐다`() {
        select(EarTestLevel.ADVANCED)
        proceed()
        select(EarTestLevel.BEGINNER)

        assertEquals(EarTestLevel.ADVANCED, state.level)
    }

    @Test
    fun `하나만 바뀌는 난이도에서는 새로 고른 답으로 바뀌고 고르지 않으면 채점하지 않는다`() {
        proceed()
        proceed()
        assertEquals(Phase.ANSWERING, state.phase)

        press(MelodyVariation.MOVED)
        press(MelodyVariation.ENDING)

        assertEquals(setOf(MelodyVariation.ENDING), state.chosenAnswers)
    }

    @Test
    fun `여럿이 바뀌는 난이도에서는 함께 바뀔 수 있는 수까지만 고르고 다시 누르면 빠진다`() {
        select(EarTestLevel.ADVANCED)
        proceed()

        press(MelodyVariation.MOVED)
        press(MelodyVariation.ENDING)
        press(MelodyVariation.RHYTHM)
        assertEquals(setOf(MelodyVariation.MOVED, MelodyVariation.ENDING), state.chosenAnswers)

        press(MelodyVariation.MOVED)
        assertEquals(setOf(MelodyVariation.ENDING), state.chosenAnswers)
    }

    @Test
    fun `바뀐 것을 모두 골라야 정답으로 세고 일부만 맞히면 놓친 것을 알려 준다`() {
        select(EarTestLevel.ADVANCED)
        proceed()
        while (state.question.answer.size < 2) {
            state.question.answer.forEach(::press)
            proceed()
            assertTrue(state.isCorrect)
            proceed()
            assertEquals(emptySet<MelodyVariation>(), state.chosenAnswers)
        }
        val correctCount = state.correctCount
        val (hit, missed) = state.question.answer.toList()
        press(hit)
        proceed()

        assertEquals(AnswerMark.HIT, state.markOf(hit))
        assertEquals(AnswerMark.MISSED, state.markOf(missed))
        assertEquals(correctCount, state.correctCount)
        assertEquals(state.question.soundOf(EarTestPart.SOLUTION).score, playedScore)
    }

    @Test
    fun `답을 확인하기 전에는 보기의 소리도 그림도 나오지 않고 확인한 뒤에는 누른 보기의 것이 나온다`() {
        proceed()
        viewModel.sendIntent(MelodyVariationTestIntent.OnStop)
        press(MelodyVariation.MOVED)
        assertNull(playedScore)
        assertNull(state.comparedMotif)

        proceed()
        assertEquals(state.question.motifWith(state.question.answer), state.comparedMotif)
        press(MelodyVariation.ENDING)

        assertEquals(state.question.soundOfAnswer(MelodyVariation.ENDING), playedScore)
        assertEquals(state.question.motifWith(setOf(MelodyVariation.ENDING)), state.comparedMotif)
        assertEquals("채점한 답은 바뀌지 않는다", setOf(MelodyVariation.MOVED), state.chosenAnswers)
    }
}
