package com.kintmin.presentation.ui.ear_training.polyrhythm_test

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.EarTestStep
import com.kintmin.domain.ear_training.model.Polyrhythm
import com.kintmin.domain.ear_training.rule.polyrhythms
import com.kintmin.domain.ear_training.rule.soundOf
import com.kintmin.domain.ear_training.rule.soundOfPolyrhythm
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.presentation.port.playback.MelodyPlayer
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.ui.ear_training.common.AnswerMark
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Sounding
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
class PolyrhythmTestViewModelTest {

    private var playedScore: MelodyScore? = null
    private val melodyPlayer = mockk<MelodyPlayer>(relaxed = true) {
        every { isPlaying } answers { playedScore != null }
        every { currentPositionMs } returns 0
        every { play(any(), any(), any()) } answers { playedScore = firstArg() }
        every { pause() } answers { playedScore = null }
    }
    private val viewModel by lazy { PolyrhythmTestViewModel(melodyPlayer, mockk<PlaybackController>(relaxed = true)) }
    private val state get() = viewModel.uiState.value

    /** 앞의 확인에서 바로 이어 누르면 두 번 누른 것으로 걸러진다. */
    private fun proceed() {
        Thread.sleep(PolyrhythmTestIntent.OnClickProceed.throttleWindow.inWholeMilliseconds + 20)
        viewModel.sendIntent(PolyrhythmTestIntent.OnClickProceed)
    }

    private fun press(polyrhythm: Polyrhythm) = viewModel.sendIntent(PolyrhythmTestIntent.OnClickPolyrhythm(polyrhythm))

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `난이도는 시작하기 전에만 바뀌고 고른 난이도로 계속 문제가 나온다`() {
        viewModel.sendIntent(PolyrhythmTestIntent.OnSelectLevel(EarTestLevel.ADVANCED))
        proceed()
        assertTrue(state.question.answer in EarTestLevel.ADVANCED.polyrhythms)

        viewModel.sendIntent(PolyrhythmTestIntent.OnSelectLevel(EarTestLevel.BEGINNER))
        assertEquals(EarTestLevel.ADVANCED, state.level)

        press(state.question.answer)
        proceed()
        proceed()
        assertTrue(state.question.answer in EarTestLevel.ADVANCED.polyrhythms)
    }

    @Test
    fun `고르지 않으면 채점하지 않고 고른 답은 확인하기 전까지 바꿀 수 있다`() {
        proceed()
        proceed()
        assertEquals(Phase.ANSWERING, state.phase)

        press(Polyrhythm.THREE_TWO)
        press(Polyrhythm.FOUR_TWO)

        assertEquals(Polyrhythm.FOUR_TWO, state.chosen)
    }

    @Test
    fun `맞힌 것만 정답으로 세고 다음 문제로 넘어가면 고른 답을 비운다`() {
        proceed()
        press(state.question.answer)
        proceed()
        assertEquals(AnswerMark.HIT, state.markOf(state.question.answer))

        proceed()
        assertNull(state.chosen)
        val wrong = state.level.polyrhythms.first { it != state.question.answer }
        press(wrong)
        proceed()

        assertEquals(AnswerMark.WRONG, state.markOf(wrong))
        assertEquals(AnswerMark.MISSED, state.markOf(state.question.answer))
        assertEquals(state.question.soundOf(EarTestPart.SOLUTION, chosen = wrong).score, playedScore)
        assertEquals(2, state.gradedCount)
        assertEquals(1, state.correctCount)
    }

    @Test
    fun `답을 확인하기 전에는 보기가 소리를 내지 않고 확인한 뒤에는 소리만 낸다`() {
        proceed()
        viewModel.sendIntent(PolyrhythmTestIntent.OnStop)
        press(Polyrhythm.THREE_TWO)
        assertNull(playedScore)

        proceed()
        press(Polyrhythm.FOUR_TWO)

        assertEquals(state.question.soundOfPolyrhythm(Polyrhythm.FOUR_TWO), playedScore)
        assertEquals("채점한 답은 바뀌지 않는다", Polyrhythm.THREE_TWO, state.chosen)
    }

    @Test
    fun `풀이의 그림은 고른 답이 울리는 동안에만 고른 답을 편다`() {
        proceed()
        val wrong = state.level.polyrhythms.first { it != state.question.answer }
        press(wrong)
        proceed()

        val shown = state.solutionLabels.indices.map { section ->
            val pulse = EarTestStep.Pulse(section, upperOrder = 0, lowerOrder = 0)
            state.copy(sounding = Sounding(EarTestPart.SOLUTION, isLeadIn = false, step = pulse)).shownPolyrhythm
        }

        val answer = state.question.answer
        assertEquals(listOf(answer, answer, answer, wrong, answer), shown)
    }
}
