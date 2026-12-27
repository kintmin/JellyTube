package com.kintmin.presentation.ui.ear_training.cadence_test

import com.kintmin.domain.ear_training.model.Cadence
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.ear_training.rule.cadences
import com.kintmin.domain.ear_training.rule.soundOf
import com.kintmin.domain.ear_training.rule.soundOfCadence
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
class CadenceTestViewModelTest {

    private var playedScore: MelodyScore? = null
    private val melodyPlayer = mockk<MelodyPlayer>(relaxed = true) {
        every { isPlaying } answers { playedScore != null }
        every { currentPositionMs } returns 0
        every { play(any(), any(), any()) } answers { playedScore = firstArg() }
        every { pause() } answers { playedScore = null }
    }
    private val viewModel by lazy { CadenceTestViewModel(melodyPlayer, mockk<PlaybackController>(relaxed = true)) }
    private val state get() = viewModel.uiState.value

    /** 앞의 확인에서 바로 이어 누르면 두 번 누른 것으로 걸러진다. */
    private fun proceed() {
        Thread.sleep(CadenceTestIntent.OnClickProceed.throttleWindow.inWholeMilliseconds + 20)
        viewModel.sendIntent(CadenceTestIntent.OnClickProceed)
    }

    private fun press(cadence: Cadence) = viewModel.sendIntent(CadenceTestIntent.OnClickCadence(cadence))

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `장조와 단조는 시작하기 전에만 바뀌고 난이도를 바꿔도 그대로다`() {
        viewModel.sendIntent(CadenceTestIntent.OnSelectTonality(Tonality.MINOR))
        viewModel.sendIntent(CadenceTestIntent.OnSelectLevel(EarTestLevel.ADVANCED))
        assertEquals(Tonality.MINOR to EarTestLevel.ADVANCED, state.question.tonality to state.level)

        proceed()
        viewModel.sendIntent(CadenceTestIntent.OnSelectTonality(Tonality.MAJOR))
        assertEquals(Tonality.MINOR, state.question.tonality)
    }

    @Test
    fun `난이도는 시작하기 전에만 바뀌고 고른 난이도로 계속 문제가 나온다`() {
        viewModel.sendIntent(CadenceTestIntent.OnSelectLevel(EarTestLevel.ADVANCED))
        proceed()
        assertTrue(state.question.answer in EarTestLevel.ADVANCED.cadences)

        viewModel.sendIntent(CadenceTestIntent.OnSelectLevel(EarTestLevel.BEGINNER))
        assertEquals(EarTestLevel.ADVANCED, state.level)

        press(state.question.answer)
        proceed()
        proceed()
        assertTrue(state.question.answer in EarTestLevel.ADVANCED.cadences)
    }

    @Test
    fun `고르지 않으면 채점하지 않고 고른 답은 확인하기 전까지 바꿀 수 있다`() {
        proceed()
        proceed()
        assertEquals(Phase.ANSWERING, state.phase)

        press(Cadence.AUTHENTIC)
        press(Cadence.HALF)

        assertEquals(Cadence.HALF, state.chosenCadence)
    }

    @Test
    fun `맞힌 것만 정답으로 세고 다음 문제로 넘어가면 고른 답을 비운다`() {
        proceed()
        press(state.question.answer)
        proceed()
        assertEquals(AnswerMark.HIT, state.markOf(state.question.answer))

        proceed()
        assertNull(state.chosenCadence)
        val wrong = state.level.cadences.first { it != state.question.answer }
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
        viewModel.sendIntent(CadenceTestIntent.OnStop)
        press(Cadence.AUTHENTIC)
        assertNull(playedScore)

        proceed()
        press(Cadence.HALF)

        assertEquals(state.question.soundOfCadence(Cadence.HALF), playedScore)
        assertEquals("채점한 답은 바뀌지 않는다", Cadence.AUTHENTIC, state.chosenCadence)
    }
}
