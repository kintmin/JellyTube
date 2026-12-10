package com.kintmin.presentation.ui.main.my_music

import com.kintmin.domain.listening_stats.model.DayPart
import com.kintmin.domain.listening_stats.model.ListenedAudioMediaKind
import com.kintmin.domain.listening_stats.model.ListenedPlaylist
import com.kintmin.domain.listening_stats.model.ListeningSummary
import com.kintmin.domain.listening_stats.model.MyMusicOverview
import com.kintmin.domain.listening_stats.usecase.GetMyMusicOverviewUseCase
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.presentation.testPlaylist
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

@OptIn(ExperimentalCoroutinesApi::class)
class MyMusicViewModelTest {

    private var overview = MyMusicOverview(
        monthSummary = ListeningSummary(Duration.ZERO, playCount = 0, audioMediaCount = 0),
        audioMediaCountByKind = emptyMap(),
        favoriteByDayPart = emptyMap(),
    )
    private val useCase = mockk<GetMyMusicOverviewUseCase> {
        every { this@mockk.invoke(any(), any()) } answers { flowOf(overview) }
    }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun uiState(): MyMusicUiState {
        var latest = MyMusicUiState()
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = MyMusicViewModel(useCase)
            backgroundScope.launch { viewModel.uiState.collect { latest = it } }
        }
        return latest
    }

    @Test
    fun `들은 기록이 없으면 아직 듣지 않은 곡이 있어도 기록 없음이다`() {
        overview = overview.copy(audioMediaCountByKind = mapOf(ListenedAudioMediaKind.UNHEARD to 12))

        val state = uiState()

        assertFalse(state.isLoading)
        assertTrue(state.hasNoRecord)
        assertEquals(12, state.countOf(ListenedAudioMediaKind.UNHEARD))
        assertEquals(0, state.countOf(ListenedAudioMediaKind.TOP))
    }

    @Test
    fun `이번 달에는 안 들었어도 예전에 들은 곡이 있으면 기록 없음이 아니다`() {
        overview = overview.copy(audioMediaCountByKind = mapOf(ListenedAudioMediaKind.STALE to 3))

        assertFalse(uiState().hasNoRecord)
    }

    @Test
    fun `시간대는 들은 것이 없어도 넷 모두 순서대로 나온다`() {
        overview = overview.copy(
            monthSummary = ListeningSummary(40.minutes, playCount = 9, audioMediaCount = 7),
            favoriteByDayPart = mapOf(
                DayPart.EVENING to ListenedPlaylist(testPlaylist(3, PlaylistType.USER), 25.minutes, playCount = 0),
            ),
        )

        val state = uiState()

        assertEquals(DayPart.entries, state.dayPartFavorites.map { it.dayPart })
        assertNull(state.dayPartFavorites.first { it.dayPart == DayPart.MORNING }.playlistName)
        val evening = state.dayPartFavorites.first { it.dayPart == DayPart.EVENING }
        assertEquals("p3", evening.playlistName)
        assertEquals(25.minutes, evening.listened)
        assertEquals(40.minutes, state.monthListened)
        assertEquals(7, state.monthAudioMediaCount)
    }
}
