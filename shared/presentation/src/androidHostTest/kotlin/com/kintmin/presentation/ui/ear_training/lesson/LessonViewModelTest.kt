package com.kintmin.presentation.ui.ear_training.lesson

import androidx.lifecycle.SavedStateHandle
import androidx.navigation.toRoute
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.Training
import com.kintmin.domain.ear_training.usecase.FetchTrainingFlowUseCase
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.presentation.ui.ear_training.common.VirtualMelodyPlayer
import com.kintmin.presentation.ui.ear_training.lesson.navigation.LessonScreenRoute
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LessonViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val melodyPlayer = VirtualMelodyPlayer(dispatcher.scheduler)
    private val fetchTrainingFlow = mockk<FetchTrainingFlowUseCase> {
        every { this@mockk.invoke() } returns flowOf(Training(emptyMap(), emptyList(), emptyList(), doneDailyTaskCount = 0))
    }

    private fun viewModel(lesson: EarLesson): LessonViewModel {
        every { any<SavedStateHandle>().toRoute(LessonScreenRoute::class, any()) } returns LessonScreenRoute(lesson.name)
        return LessonViewModel(SavedStateHandle(), melodyPlayer, mockk(relaxed = true), fetchTrainingFlow)
    }

    private val MelodyScore?.firstMidi
        get() = checkNotNull(this).layers.filterIsInstance<MelodyNoteLayer>().flatMap { it.notes }.minBy { it.startTick }.midi

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        mockkStatic("androidx.navigation.SavedStateHandleKt")
    }

    @After
    fun tearDown() {
        unmockkStatic("androidx.navigation.SavedStateHandleKt")
        Dispatchers.resetMain()
    }

    @Test
    fun `어느 과에서든 들어 보는 카드마다 소리가 하나씩 있다`() = EarLesson.entries.forEach { lesson ->
        assertEquals("$lesson", lesson.soundTexts.size, lesson.sounds().size)
    }

    @Test
    fun `누른 소리가 울리는 동안만 울리는 것으로 보이고 다시 누르면 멈춘다`() = runTest(dispatcher) {
        val viewModel = viewModel(EarLesson.INTERVAL_FIFTH)
        backgroundScope.launch { viewModel.uiState.collect {} }
        val playingSound = { viewModel.uiState.value.playingSound }

        viewModel.sendIntent(LessonIntent.OnClickSound(1))
        assertEquals(1, playingSound())
        viewModel.sendIntent(LessonIntent.OnClickSound(2))
        assertEquals(2, playingSound())

        viewModel.sendIntent(LessonIntent.OnClickSound(2))
        assertNull(playingSound())
        assertNull(melodyPlayer.playing)

        viewModel.sendIntent(LessonIntent.OnClickSound(0))
        advanceUntilIdle()
        assertNull("다 울렸다", playingSound())
    }

    @Test
    fun `건반은 차례로 들은 음계와 같은 높이에서 울린다`() = runTest(dispatcher) {
        val viewModel = viewModel(EarLesson.DEGREE_MAJOR)

        viewModel.sendIntent(LessonIntent.OnClickSound(0))
        val scaleStart = melodyPlayer.playing.firstMidi
        viewModel.sendIntent(LessonIntent.OnClickKey(0))

        assertEquals(scaleStart, melodyPlayer.playing.firstMidi)
    }
}
