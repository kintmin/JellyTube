package com.kintmin.presentation.ui.ear_training.absolute_pitch

import com.kintmin.presentation.ui.ear_training.common.VirtualMelodyPlayer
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
class AbsolutePitchViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val player = VirtualMelodyPlayer(dispatcher.scheduler)
    private val viewModel by lazy { AbsolutePitchViewModel(player, mockk(relaxed = true)) }
    private val state get() = viewModel.uiState.value

    private fun answer(key: Int) {
        viewModel.sendIntent(AbsolutePitchIntent.OnClickKey(key))
        viewModel.sendIntent(AbsolutePitchIntent.OnClickProceed)
    }

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `시작하기 전에는 소리도 답도 없고 고르지 않으면 넘어가지 않는다`() {
        viewModel.sendIntent(AbsolutePitchIntent.OnClickKey(3))
        assertNull(state.chosenKey)
        assertNull(player.playing)

        viewModel.sendIntent(AbsolutePitchIntent.OnClickProceed)
        assertTrue(player.isPlaying)
        viewModel.sendIntent(AbsolutePitchIntent.OnClickProceed)
        assertTrue(state.answers.isEmpty())
    }

    @Test
    fun `모두 답하면 소리가 그치고 맞힌 것과 반음 빗나간 것을 센다`() {
        val answers = state.questions.map { it.answer.single() }
        val chosen = answers.mapIndexed { index, key ->
            when (index) {
                0 -> (key + 1) % answers.size
                1 -> (key + 5) % answers.size
                else -> key
            }
        }
        viewModel.sendIntent(AbsolutePitchIntent.OnClickProceed)

        chosen.dropLast(1).forEach(::answer)
        assertFalse(state.isFinished)
        answer(chosen.last())

        assertTrue(state.isFinished)
        assertNull(player.playing)
        assertEquals(answers.size - 2, state.hitCount)
        assertEquals(1, state.nearMissCount)
    }

    @Test
    fun `한 번 더 하면 답을 비우고 처음부터 시작한다`() {
        viewModel.sendIntent(AbsolutePitchIntent.OnClickProceed)
        state.questions.forEach { answer(it.answer.single()) }

        viewModel.sendIntent(AbsolutePitchIntent.OnClickRestart)

        assertFalse(state.isStarted)
        assertTrue(state.answers.isEmpty())
    }
}
