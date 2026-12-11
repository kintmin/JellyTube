package com.kintmin.presentation.ui.year_in_listening

import com.kintmin.domain.listening_stats.model.ListeningSummary
import com.kintmin.domain.listening_stats.model.YearInListening
import com.kintmin.domain.listening_stats.usecase.GetYearInListeningUseCase
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

@OptIn(ExperimentalCoroutinesApi::class)
class YearInListeningViewModelTest {

    private val useCase = mockk<GetYearInListeningUseCase> {
        every { this@mockk.invoke(any(), any()) } answers {
            val year = firstArg<Int>()
            val playCount = if (year == 2026) 10 else 0
            flowOf(
                YearInListening(
                    year = year,
                    summary = ListeningSummary(listened = playCount.hours, playCount = playCount, audioMediaCount = playCount),
                    topAudioMedias = emptyList(),
                    topPlaylists = emptyList(),
                    listenedByMonth = List(12) { Duration.ZERO },
                )
            )
        }
    }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `올해에서 시작하고 올해보다 뒤로는 넘어가지 않는다`() = runTest(UnconfinedTestDispatcher()) {
        val viewModel = YearInListeningViewModel(useCase, currentYear = 2026)
        backgroundScope.launch { viewModel.uiState.collect {} }

        assertEquals(2026, viewModel.uiState.value.year)
        assertFalse(viewModel.uiState.value.hasNextYear)
        assertEquals(10, viewModel.uiState.value.playCount)

        viewModel.sendIntent(YearInListeningIntent.OnClickNextYear)

        assertEquals(2026, viewModel.uiState.value.year)
    }

    @Test
    fun `앞 해로 넘기면 그 해의 값이 나오고 기록이 없으면 없다고 알린다`() = runTest(UnconfinedTestDispatcher()) {
        val viewModel = YearInListeningViewModel(useCase, currentYear = 2026)
        backgroundScope.launch { viewModel.uiState.collect {} }

        viewModel.sendIntent(YearInListeningIntent.OnClickPreviousYear)

        val state = viewModel.uiState.value
        assertEquals(2025, state.year)
        assertTrue(state.hasNextYear)
        assertTrue(state.hasNoRecord)

        viewModel.sendIntent(YearInListeningIntent.OnClickNextYear)

        assertEquals(2026, viewModel.uiState.value.year)
        assertFalse(viewModel.uiState.value.hasNoRecord)
    }
}
