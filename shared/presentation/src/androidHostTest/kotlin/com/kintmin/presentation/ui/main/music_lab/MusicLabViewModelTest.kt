package com.kintmin.presentation.ui.main.music_lab

import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MusicLabViewModelTest {

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `화면이 구독하기 전에 기록을 읽기 시작한다`() = runTest(UnconfinedTestDispatcher()) {
        val growth = SeaCreatureGrowth(lengthMillimeters = 73)
        val viewModel = MusicLabViewModel(
            fetchSeaCreatureGrowthFlowUseCase = mockk { every { this@mockk() } returns flowOf(growth) },
            fetchAchievementStatusFlowUseCase = mockk { every { this@mockk() } returns flowOf(mockk()) },
            fetchArcadeBestFlowUseCase = mockk { every { this@mockk() } returns flowOf(emptyMap()) },
            fetchTrainingFlowUseCase = mockk { every { this@mockk() } returns flowOf(mockk()) },
        )

        assertEquals(growth, viewModel.uiState.value.growth)
    }
}
