package com.kintmin.presentation.ui.ear_training.bass_line_test

import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.ear_training.rule.bassLineKeys
import com.kintmin.domain.ear_training.rule.soundOf
import com.kintmin.domain.ear_training.rule.soundOfKey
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
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BassLineTestViewModelTest {

    private var playedScore: MelodyScore? = null
    private val melodyPlayer = mockk<MelodyPlayer>(relaxed = true) {
        every { isPlaying } answers { playedScore != null }
        every { currentPositionMs } returns 0
        every { play(any(), any(), any()) } answers { playedScore = firstArg() }
        every { pause() } answers { playedScore = null }
    }
    private val viewModel by lazy { BassLineTestViewModel(melodyPlayer, mockk<PlaybackController>(relaxed = true)) }
    private val state get() = viewModel.uiState.value

    /** 앞의 확인에서 바로 이어 누르면 두 번 누른 것으로 걸러진다. */
    private fun proceed() {
        Thread.sleep(BassLineTestIntent.OnClickProceed.throttleWindow.inWholeMilliseconds + 20)
        viewModel.sendIntent(BassLineTestIntent.OnClickProceed)
    }

    private fun press(vararg keys: Int) = keys.forEach { viewModel.sendIntent(BassLineTestIntent.OnClickKey(it)) }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `누른 차례대로 칸이 차고 같은 음도 거듭 넣을 수 있으며 다 차면 더 들어가지 않는다`() {
        proceed()

        press(0, 7, 0, 5, 9)

        assertEquals(listOf(0, 7, 0, 5), state.chosenKeys)
    }

    @Test
    fun `비운 칸부터 다시 차고 다른 칸은 그대로다`() {
        proceed()
        press(0, 7, 9, 5)

        viewModel.sendIntent(BassLineTestIntent.OnClickSlot(1))
        assertEquals(listOf(0, null, 9, 5), state.chosenKeys)

        press(4)
        assertEquals(listOf(0, 4, 9, 5), state.chosenKeys)
    }

    @Test
    fun `나오지 않는 건반은 칸을 채우지 않는다`() {
        proceed()

        press(*((0..11) - Tonality.MAJOR.bassLineKeys).toIntArray())

        assertTrue(state.chosenKeys.all { it == null })
    }

    @Test
    fun `장조와 단조는 시작하기 전에만 바뀌고 고른 조로 계속 문제가 나온다`() {
        viewModel.sendIntent(BassLineTestIntent.OnSelectTonality(Tonality.MINOR))
        proceed()
        viewModel.sendIntent(BassLineTestIntent.OnSelectTonality(Tonality.MAJOR))
        assertEquals(Tonality.MINOR, state.question.tonality)

        press(*state.question.answer.toIntArray())
        proceed()
        proceed()
        assertEquals(Tonality.MINOR, state.question.tonality)
    }

    @Test
    fun `칸이 비어 있으면 채점하지 않는다`() {
        proceed()
        press(*state.question.answer.dropLast(1).toIntArray())

        proceed()

        assertEquals(Phase.ANSWERING, state.phase)
    }

    @Test
    fun `차례까지 맞아야 정답으로 세고 다음 문제로 넘어가면 칸을 비운다`() {
        proceed()
        val first = state.question
        press(*first.answer.toIntArray())
        proceed()
        assertTrue(state.isCorrect)
        assertEquals(first.soundOf(EarTestPart.SOLUTION).score, playedScore)

        proceed()
        assertNotEquals(first, state.question)
        assertTrue(state.chosenKeys.all { it == null })

        val swapped = state.question.answer.let { listOf(it[1], it[0]) + it.drop(2) }
        press(*swapped.toIntArray())
        proceed()

        assertFalse(state.isCorrect)
        assertEquals(2, state.hitCount)
        assertEquals(2, state.gradedCount)
        assertEquals(1, state.correctCount)
    }

    @Test
    fun `답을 확인하기 전에는 건반이 소리를 내지 않고 확인한 뒤에는 소리만 낸다`() {
        proceed()
        viewModel.sendIntent(BassLineTestIntent.OnStop)
        press(0, 0, 0, 0)
        assertNull(playedScore)

        proceed()
        press(4)
        viewModel.sendIntent(BassLineTestIntent.OnClickSlot(0))

        assertEquals(state.question.soundOfKey(4), playedScore)
        assertEquals("채점한 답은 바뀌지 않는다", listOf(0, 0, 0, 0), state.chosenKeys)
    }
}
