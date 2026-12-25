package com.kintmin.presentation.ui.ear_training.pitch_test

import androidx.lifecycle.SavedStateHandle
import androidx.navigation.toRoute
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.PitchTest
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.ear_training.rule.keysIn
import com.kintmin.domain.ear_training.rule.soundOf
import com.kintmin.domain.ear_training.rule.soundOfKey
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.presentation.port.playback.MelodyPlayer
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.ui.ear_training.common.AnswerMark
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.pitch_test.navigation.PitchTestScreenRoute
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PitchTestViewModelTest {

    private var playedScore: MelodyScore? = null
    private val melodyPlayer = mockk<MelodyPlayer>(relaxed = true) {
        every { isPlaying } answers { playedScore != null }
        every { currentPositionMs } returns 0
        every { play(any(), any(), any()) } answers { playedScore = firstArg() }
        every { pause() } answers { playedScore = null }
    }
    private val playbackController = mockk<PlaybackController>(relaxed = true)

    private fun viewModel(test: PitchTest): PitchTestViewModel {
        every {
            any<SavedStateHandle>().toRoute(PitchTestScreenRoute::class, any())
        } returns PitchTestScreenRoute(test.name)
        return PitchTestViewModel(SavedStateHandle(), melodyPlayer, playbackController)
    }

    private val PitchTestViewModel.state get() = uiState.value

    /** 앞의 확인에서 바로 이어 누르면 두 번 누른 것으로 걸러진다. */
    private fun PitchTestViewModel.proceed() {
        Thread.sleep(PitchTestIntent.OnClickProceed.throttleWindow.inWholeMilliseconds + 20)
        sendIntent(PitchTestIntent.OnClickProceed)
    }

    private fun PitchTestViewModel.choose(keys: Collection<Int>) =
        keys.forEach { sendIntent(PitchTestIntent.OnClickKey(it)) }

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

    @Test
    fun `장조와 단조는 시작하기 전에만 바뀌고 고른 조로 계속 문제가 나온다`() {
        val viewModel = viewModel(PitchTest.RELATIVE_NOTE)
        viewModel.sendIntent(PitchTestIntent.OnSelectTonality(Tonality.MINOR))
        viewModel.proceed()
        viewModel.sendIntent(PitchTestIntent.OnSelectTonality(Tonality.MAJOR))
        assertEquals(Tonality.MINOR, viewModel.state.question.tonality)

        viewModel.choose(viewModel.state.question.answer)
        viewModel.proceed()
        viewModel.proceed()
        assertEquals(Tonality.MINOR, viewModel.state.question.tonality)
    }

    @Test
    fun `누르기 전에는 소리를 내지 않고 누르면 듣던 곡을 멈추고 문제를 들려준다`() {
        every { playbackController.isPlaying } returns true
        val viewModel = viewModel(PitchTest.RELATIVE_NOTE)
        assertNull(playedScore)

        viewModel.proceed()

        verify { playbackController.pause() }
        assertEquals(viewModel.state.question.soundOf(EarTestPart.WHOLE).score, playedScore)
    }

    @Test
    fun `답을 확인하기 전에는 건반이 소리를 내지 않고 확인한 뒤에는 낸다`() {
        val viewModel = viewModel(PitchTest.ABSOLUTE_NOTE)
        viewModel.proceed()
        viewModel.sendIntent(PitchTestIntent.OnStop)

        viewModel.choose(listOf(0))
        assertNull(playedScore)

        viewModel.proceed()
        viewModel.choose(listOf(4))
        assertEquals(viewModel.state.question.soundOfKey(4), playedScore)
        assertEquals("채점한 답은 바뀌지 않는다", setOf(0), viewModel.state.chosenKeys)
    }

    @Test
    fun `한 음은 새로 누른 것으로 바뀌고 화음은 정해진 수까지만 골라진다`() {
        val note = viewModel(PitchTest.ABSOLUTE_NOTE).apply { proceed() }
        note.choose(listOf(1, 2))
        assertEquals(setOf(2), note.state.chosenKeys)

        val chord = viewModel(PitchTest.ABSOLUTE_CHORD).apply { proceed() }
        chord.choose(listOf(1, 2, 3, 4))
        assertEquals(setOf(1, 2, 3), chord.state.chosenKeys)
        chord.choose(listOf(1, 4))
        assertEquals(setOf(2, 3, 4), chord.state.chosenKeys)
    }

    @Test
    fun `수를 채우지 않으면 채점하지 않는다`() {
        val viewModel = viewModel(PitchTest.RELATIVE_CHORD)
        viewModel.proceed()
        viewModel.choose(viewModel.state.question.answer.take(2))

        viewModel.proceed()

        assertEquals(Phase.ANSWERING, viewModel.state.phase)
    }

    @Test
    fun `나오지 않는 건반은 고를 수 없다`() {
        val viewModel = viewModel(PitchTest.RELATIVE_NOTE)
        viewModel.proceed()

        viewModel.choose((0..11) - PitchTest.RELATIVE_NOTE.keysIn(Tonality.MAJOR))

        assertTrue(viewModel.state.chosenKeys.isEmpty())
    }

    @Test
    fun `맞힌 문제만 정답으로 세고 다음 문제로 넘어가면 답을 비운다`() {
        val viewModel = viewModel(PitchTest.ABSOLUTE_CHORD)
        viewModel.proceed()
        val first = viewModel.state.question
        viewModel.choose(first.answer)
        viewModel.proceed()
        assertTrue(viewModel.state.isCorrect)

        viewModel.proceed()
        assertNotEquals(first, viewModel.state.question)
        assertEquals(Phase.ANSWERING, viewModel.state.phase)
        assertTrue(viewModel.state.chosenKeys.isEmpty())

        val answer = viewModel.state.question.answer
        val wrong = (0..11).first { it !in answer }
        viewModel.choose(answer.take(2) + wrong)
        viewModel.proceed()

        assertFalse(viewModel.state.isCorrect)
        assertEquals(2, viewModel.state.gradedCount)
        assertEquals(1, viewModel.state.correctCount)
        assertEquals(AnswerMark.WRONG, viewModel.state.keyStateOf(wrong))
        assertEquals(AnswerMark.HIT, viewModel.state.keyStateOf(answer.first()))
        assertEquals(AnswerMark.MISSED, viewModel.state.keyStateOf(answer.last()))
    }

    @Test
    fun `확인을 두 번 눌러도 채점 결과를 지나치지 않는다`() {
        val viewModel = viewModel(PitchTest.ABSOLUTE_NOTE)
        viewModel.proceed()
        viewModel.choose(listOf(0))

        viewModel.proceed()
        viewModel.sendIntent(PitchTestIntent.OnClickProceed)

        assertEquals(Phase.GRADED, viewModel.state.phase)
    }

    @Test
    fun `화면을 벗어나면 소리를 멈춘다`() {
        val viewModel = viewModel(PitchTest.ABSOLUTE_NOTE)
        viewModel.proceed()

        viewModel.sendIntent(PitchTestIntent.OnStop)

        assertNull(playedScore)
        assertNull(viewModel.state.sounding)
    }
}
