package com.kintmin.presentation.ui.ear_training.progression_test

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.ProgressionChord
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.ear_training.rule.soundOfChord
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.presentation.port.playback.MelodyPlayer
import com.kintmin.presentation.port.playback.PlaybackController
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProgressionTestViewModelTest {

    private var playedScore: MelodyScore? = null
    private val melodyPlayer = mockk<MelodyPlayer>(relaxed = true) {
        every { isPlaying } answers { playedScore != null }
        every { currentPositionMs } returns 0
        every { play(any(), any(), any()) } answers { playedScore = firstArg() }
        every { pause() } answers { playedScore = null }
    }
    private val viewModel by lazy { ProgressionTestViewModel(melodyPlayer, mockk<PlaybackController>(relaxed = true)) }
    private val state get() = viewModel.uiState.value

    /** 앞의 확인에서 바로 이어 누르면 두 번 누른 것으로 걸러진다. */
    private fun proceed() {
        Thread.sleep(ProgressionTestIntent.OnClickProceed.throttleWindow.inWholeMilliseconds + 20)
        viewModel.sendIntent(ProgressionTestIntent.OnClickProceed)
    }

    private fun press(vararg chords: ProgressionChord) =
        chords.forEach { viewModel.sendIntent(ProgressionTestIntent.OnClickChord(it)) }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `장조와 단조는 시작하기 전에만 바뀌고 난이도를 바꿔도 그대로다`() {
        viewModel.sendIntent(ProgressionTestIntent.OnSelectTonality(Tonality.MINOR))
        viewModel.sendIntent(ProgressionTestIntent.OnSelectLevel(EarTestLevel.ADVANCED))
        assertEquals(Tonality.MINOR to EarTestLevel.ADVANCED, state.question.tonality to state.level)

        proceed()
        viewModel.sendIntent(ProgressionTestIntent.OnSelectTonality(Tonality.MAJOR))
        assertEquals(Tonality.MINOR, state.question.tonality)
    }

    @Test
    fun `난이도는 시작하기 전에만 바뀌고 고른 난이도로 계속 문제가 나온다`() {
        viewModel.sendIntent(ProgressionTestIntent.OnSelectLevel(EarTestLevel.ADVANCED))
        proceed()
        assertTrue(state.question.answer.any { it.level == EarTestLevel.ADVANCED })

        viewModel.sendIntent(ProgressionTestIntent.OnSelectLevel(EarTestLevel.BEGINNER))
        assertEquals(EarTestLevel.ADVANCED, state.level)

        press(*state.question.answer.toTypedArray())
        proceed()
        proceed()
        assertTrue(state.question.answer.any { it.level == EarTestLevel.ADVANCED })
    }

    @Test
    fun `누른 차례대로 칸이 차고 비운 칸부터 다시 차며 다 차면 더 들어가지 않는다`() {
        proceed()
        press(ProgressionChord.ONE, ProgressionChord.FOUR, ProgressionChord.ONE, ProgressionChord.FIVE, ProgressionChord.FOUR)
        assertEquals(
            listOf(ProgressionChord.ONE, ProgressionChord.FOUR, ProgressionChord.ONE, ProgressionChord.FIVE),
            state.chosenChords,
        )

        viewModel.sendIntent(ProgressionTestIntent.OnClickSlot(1))
        press(ProgressionChord.FIVE)

        assertEquals(
            listOf(ProgressionChord.ONE, ProgressionChord.FIVE, ProgressionChord.ONE, ProgressionChord.FIVE),
            state.chosenChords,
        )
    }

    @Test
    fun `칸이 비어 있으면 채점하지 않는다`() {
        proceed()
        press(*state.question.answer.dropLast(1).toTypedArray())

        proceed()

        assertEquals(Phase.ANSWERING, state.phase)
    }

    @Test
    fun `차례까지 맞아야 정답으로 세고 다음 문제로 넘어가면 칸을 비운다`() {
        proceed()
        press(*state.question.answer.toTypedArray())
        proceed()
        assertTrue(state.isCorrect)

        proceed()
        assertTrue(state.chosenChords.all { it == null })
        val swapped = state.question.answer.let { listOf(it[1], it[0]) + it.drop(2) }
        press(*swapped.toTypedArray())
        proceed()

        assertFalse(state.isCorrect)
        assertEquals(2, state.hitCount)
        assertEquals(2, state.gradedCount)
        assertEquals(1, state.correctCount)
    }

    @Test
    fun `답을 확인하기 전에는 화음이 소리를 내지 않고 확인한 뒤에는 소리만 낸다`() {
        proceed()
        viewModel.sendIntent(ProgressionTestIntent.OnStop)
        val chosen = List(state.chosenChords.size) { ProgressionChord.ONE }
        press(*chosen.toTypedArray())
        assertNull(playedScore)

        proceed()
        press(ProgressionChord.FIVE)
        viewModel.sendIntent(ProgressionTestIntent.OnClickSlot(0))

        assertEquals(state.question.soundOfChord(ProgressionChord.FIVE), playedScore)
        assertEquals("채점한 답은 바뀌지 않는다", chosen, state.chosenChords)
    }
}
