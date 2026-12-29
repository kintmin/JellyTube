package com.kintmin.presentation.ui.main.playlist

import com.kintmin.domain.playlist.model.DownloadTargetPlaylists
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.domain.playlist.model.PlaylistViewMode
import com.kintmin.domain.playlist.usecase.AddNewPlaylistUseCase
import com.kintmin.presentation.testPlaylist
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlaylistViewModelTest {

    private val isSecretModeEnabled = MutableStateFlow(true)
    private val addNewPlaylist = mockk<AddNewPlaylistUseCase> {
        coEvery { this@mockk(any(), any()) } returns Result.success(30)
    }

    private fun viewModel() = PlaylistViewModel(
        fetchAllPlaylistFlowUseCase = mockk {
            every { this@mockk() } returns flowOf(listOf(testPlaylist(1, PlaylistType.USER), testPlaylist(2, PlaylistType.SECRET)))
        },
        fetchDownloadTargetPlaylistsFlowUseCase = mockk {
            every { this@mockk() } returns flowOf(DownloadTargetPlaylists(targetId = null, selectable = emptyList()))
        },
        fetchPlaylistViewModeFlowUseCase = mockk { every { this@mockk() } returns flowOf(PlaylistViewMode.DEFAULT) },
        fetchSecretModeEnabledFlowUseCase = mockk { every { this@mockk() } returns isSecretModeEnabled },
        listeningModeEntry = mockk(),
        addNewPlaylistUseCase = addNewPlaylist,
        deletePlaylistUseCase = mockk(),
        updatePlaylistSequenceUseCase = mockk(),
        updatePlaylistViewModeUseCase = mockk(),
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `비밀로 만들면 비밀 플레이리스트로 만들고 만들었다고 알린다`() = runTest {
        val viewModel = viewModel()

        viewModel.sendIntent(PlaylistIntent.MakeNewPlaylist("새 목록", PlaylistType.SECRET))

        assertTrue(viewModel.eventFlow.first() is PlaylistEvent.ShowToast)
        coVerify { addNewPlaylist("새 목록", PlaylistType.SECRET) }
    }

    @Test
    fun `비밀모드가 꺼지면 비밀 플레이리스트 이름을 내보내지 않는다`() = runTest {
        val viewModel = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        assertEquals(listOf("p1"), viewModel.uiState.value.playlists.map { it.name })
        assertEquals(listOf("p2"), viewModel.uiState.value.secretPlaylistNames)

        isSecretModeEnabled.value = false

        assertNull(viewModel.uiState.value.secretPlaylistNames)
    }
}
