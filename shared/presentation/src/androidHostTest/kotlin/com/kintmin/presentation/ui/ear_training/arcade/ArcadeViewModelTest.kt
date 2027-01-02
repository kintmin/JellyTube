package com.kintmin.presentation.ui.ear_training.arcade

import com.kintmin.domain.ear_training.model.ArcadeGame
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.ear_training.usecase.FetchArcadeBestFlowUseCase
import com.kintmin.domain.ear_training.usecase.FetchLastArcadeGameUseCase
import com.kintmin.domain.ear_training.usecase.FetchSeaCreatureGrowthFlowUseCase
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.ui.ear_training.common.VirtualMelodyPlayer
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ArcadeViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val melodyPlayer = VirtualMelodyPlayer(dispatcher.scheduler)
    private val playbackController = mockk<PlaybackController>(relaxed = true) { every { isPlaying } returns false }
    private val viewModel by lazy {
        ArcadeViewModel(
            melodyPlayer = melodyPlayer,
            playbackController = playbackController,
            fetchArcadeBestFlowUseCase = mockk<FetchArcadeBestFlowUseCase> { every { this@mockk.invoke() } returns flowOf(emptyMap()) },
            fetchSeaCreatureGrowthFlowUseCase = mockk<FetchSeaCreatureGrowthFlowUseCase> {
                every { this@mockk.invoke() } returns flowOf(SeaCreatureGrowth())
            },
            fetchLastArcadeGameUseCase = mockk<FetchLastArcadeGameUseCase> { coEvery { this@mockk.invoke() } returns ArcadeGame.METER },
        )
    }

    /** 지금까지 울린 것으로 보인 자리. */
    private val heard = mutableListOf<Int?>()

    private fun TestScope.open() = backgroundScope.launch {
        viewModel.uiState.collect { state -> if (state != null && state.playingSample != heard.lastOrNull()) heard += state.playingSample }
    }

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `어느 게임이든 들려줄 소리마다 부르는 말이 다르다`() = ArcadeGame.entries.forEach { game ->
        val samples = arcadeSamplesOf(game)

        assertEquals("$game", samples.size, samples.distinctBy { it.text }.size)
        assertEquals("$game", samples.size, samples.distinctBy { it.sound }.size)
        assertNotNull("$game", samples.firstOrNull())
    }

    @Test
    fun `화면을 열면 마지막으로 한 게임이 골라져 있고 소리는 나지 않는다`() = runTest(dispatcher) {
        open()

        assertEquals(ArcadeGame.METER, viewModel.uiState.value?.selected)
        assertNull(melodyPlayer.playing)
    }

    @Test
    fun `게임을 고르면 견줄 소리가 차례로 모두 울린다`() = runTest(dispatcher) {
        open()

        viewModel.sendIntent(ArcadeIntent.OnSelectGame(ArcadeGame.CHORD_KIND))
        advanceUntilIdle()

        assertEquals(listOf(0, 1, null), heard)
        assertNull(melodyPlayer.playing)
    }

    @Test
    fun `칸을 채우는 게임은 소리가 나는 칸을 그때마다 알리고 다 들려주면 거둔다`() = runTest(dispatcher) {
        open()
        val cells = mutableListOf<Int?>()
        backgroundScope.launch { viewModel.uiState.collect { cells += it?.soundingCell } }

        listOf(ArcadeGame.DRUM_RHYTHM, ArcadeGame.MELODY_RHYTHM).forEach { game ->
            cells.clear()
            viewModel.sendIntent(ArcadeIntent.OnSelectGame(game))
            advanceUntilIdle()

            val rhythm = checkNotNull(viewModel.uiState.value?.samples?.single()?.rhythm)
            val sounded = cells.filterNotNull().distinct()
            assertEquals("$game", 0, sounded.first())
            assertEquals("$game", sounded.sorted(), sounded)
            assertTrue("$game", sounded.containsAll(rhythm.answer.map { it.cell }))
            assertNull("$game", cells.last())
        }
    }

    @Test
    fun `울리는 동안 다른 게임을 고르면 앞의 게임은 더 울리지 않는다`() = runTest(dispatcher) {
        open()
        viewModel.sendIntent(ArcadeIntent.OnSelectGame(ArcadeGame.CHORD_KIND))

        viewModel.sendIntent(ArcadeIntent.OnSelectGame(ArcadeGame.PITCH))
        assertEquals(viewModel.uiState.value?.samples?.single()?.sound?.score, melodyPlayer.playing)
        advanceUntilIdle()
        assertNull(viewModel.uiState.value?.playingSample)

        viewModel.sendIntent(ArcadeIntent.OnSelectGame(ArcadeGame.CHORD_KIND))
        viewModel.sendIntent(ArcadeIntent.OnSelectGame(null))
        assertNull("섞어서 한 판", melodyPlayer.playing)
    }

    @Test
    fun `울리는 소리를 다시 누르면 멈추고 멈춘 소리를 누르면 그것만 울린다`() = runTest(dispatcher) {
        open()
        viewModel.sendIntent(ArcadeIntent.OnSelectGame(ArcadeGame.CHORD_KIND))

        viewModel.sendIntent(ArcadeIntent.OnClickSample(0))
        assertNull(melodyPlayer.playing)
        viewModel.sendIntent(ArcadeIntent.OnClickSample(1))
        advanceUntilIdle()

        assertEquals(listOf(0, null, 1, null), heard)
    }

    @Test
    fun `듣는 사이 사용자가 곡을 다시 틀면 남은 소리를 내지 않는다`() = runTest(dispatcher) {
        open()
        viewModel.sendIntent(ArcadeIntent.OnSelectGame(ArcadeGame.CHORD_KIND))

        every { playbackController.isPlaying } returns true
        advanceUntilIdle()

        assertEquals(listOf(0, null), heard)
    }
}
