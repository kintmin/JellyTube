package com.kintmin.presentation.ui.ear_training.rhythm_test

import androidx.lifecycle.SavedStateHandle
import androidx.navigation.toRoute
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.RhythmHit
import com.kintmin.domain.ear_training.model.RhythmLine
import com.kintmin.domain.ear_training.model.RhythmTest
import com.kintmin.domain.ear_training.rule.sound
import com.kintmin.domain.ear_training.rule.soundOfComparison
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.presentation.port.playback.MelodyPlayer
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.ui.ear_training.common.AnswerMark
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.rhythm_test.navigation.RhythmTestScreenRoute
import com.kintmin.presentation.ui.melody_edit.view.melodyRollRows
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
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
class RhythmTestViewModelTest {

    private var playedScore: MelodyScore? = null
    private var positionMs = 0L
    private val melodyPlayer = mockk<MelodyPlayer>(relaxed = true) {
        every { isPlaying } answers { playedScore != null }
        every { currentPositionMs } answers { positionMs }
        every { play(any(), any(), any()) } answers { playedScore = firstArg() }
        every { pause() } answers { playedScore = null }
    }
    private var test = RhythmTest.DRUMS
    private val viewModel by lazy {
        every {
            any<SavedStateHandle>().toRoute(RhythmTestScreenRoute::class, any())
        } returns RhythmTestScreenRoute(test.name)
        RhythmTestViewModel(SavedStateHandle(), melodyPlayer, mockk<PlaybackController>(relaxed = true))
    }
    private val state get() = viewModel.uiState.value

    /** 앞의 확인에서 바로 이어 누르면 두 번 누른 것으로 걸러진다. */
    private fun proceed() {
        Thread.sleep(RhythmTestIntent.OnClickProceed.throttleWindow.inWholeMilliseconds + 20)
        viewModel.sendIntent(RhythmTestIntent.OnClickProceed)
    }

    private fun press(hit: RhythmHit) = viewModel.sendIntent(RhythmTestIntent.OnClickCell(hit))

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        mockkStatic("androidx.navigation.SavedStateHandleKt")
    }

    @After
    fun tearDown() {
        unmockkStatic("androidx.navigation.SavedStateHandleKt")
        Dispatchers.resetMain()
    }

    private fun select(level: EarTestLevel) = viewModel.sendIntent(RhythmTestIntent.OnSelectLevel(level))

    @Test
    fun `난이도는 시작하기 전에만 바뀐다`() {
        select(EarTestLevel.ADVANCED)
        proceed()
        select(EarTestLevel.BEGINNER)

        assertEquals(EarTestLevel.ADVANCED, state.level)
    }

    @Test
    fun `멜로디로 들어오면 난이도를 바꾸거나 다음 문제로 넘어가도 멜로디로 묻는다`() {
        test = RhythmTest.MELODY
        select(EarTestLevel.ADVANCED)
        assertEquals(RhythmTest.MELODY, state.question.test)

        proceed()
        press(state.question.answer.first())
        proceed()
        proceed()
        assertEquals(Phase.ANSWERING, state.phase)
        assertEquals(RhythmTest.MELODY, state.question.test)
    }

    @Test
    fun `칸은 답하는 동안에만 채우고 다시 누르면 비며 하나도 채우지 않으면 채점하지 않는다`() {
        val hit = state.question.answer.first()
        press(hit)
        assertEquals(emptySet<RhythmHit>(), state.chosenHits)

        proceed()
        press(hit)
        assertEquals(setOf(hit), state.chosenHits)
        press(hit)
        proceed()
        assertEquals(Phase.ANSWERING, state.phase)

        press(hit)
        proceed()
        press(hit)
        assertEquals("채점한 답은 바뀌지 않는다", setOf(hit), state.chosenHits)
    }

    @Test
    fun `모든 칸이 맞아야 정답으로 세고 다음 문제로 넘어가면 채운 칸을 비운다`() {
        proceed()
        state.question.answer.forEach(::press)
        proceed()
        assertTrue(state.isCorrect)
        assertEquals(1, state.correctCount)
        assertEquals(state.question.sound.score, playedScore)

        proceed()
        assertEquals(emptySet<RhythmHit>(), state.chosenHits)
        state.question.answer.drop(1).forEach(::press)
        proceed()
        assertEquals(1, state.correctCount)
    }

    @Test
    fun `틀리면 놓친 칸과 잘못 채운 칸을 가려 알려 주고 채운 리듬과 정답을 이어 들려준다`() {
        proceed()
        val answer = state.question.answer
        val hit = answer.first()
        val wrong = (0 until state.question.cellCount).map { RhythmHit(hit.line, it) }.first { it !in answer }
        press(hit)
        press(wrong)
        proceed()

        assertEquals(AnswerMark.HIT, state.markOf(hit))
        assertEquals(AnswerMark.WRONG, state.markOf(wrong))
        assertEquals(setOf(AnswerMark.MISSED), (answer - hit).map(state::markOf).toSet())
        assertEquals(state.question.soundOfComparison(setOf(hit, wrong)).score, playedScore)
    }

    @Test
    fun `소리가 다 나면 드럼의 여운을 재생하는 중이어도 다시 듣기가 멈추지 않고 다시 들려준다`() {
        positionMs = 60_000
        proceed()
        assertNull(state.sounding)
        playedScore = null

        viewModel.sendIntent(RhythmTestIntent.OnClickListen(EarTestPart.WHOLE))

        assertEquals(state.question.sound.score, playedScore)
    }

    @Test
    fun `줄의 이름과 차례가 멜로디 만들기의 드럼과 같다`() {
        val rows = melodyRollRows(MelodyInstrument.DRUMS).filter { row -> RhythmLine.entries.any { it.drumMidi == row.midi } }

        assertEquals(rows.map { it.midi to it.label }, RhythmLine.entries.filter { it.drumMidi != null }.map { it.drumMidi to it.label })
    }
}
