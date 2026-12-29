package com.kintmin.presentation.ui.file_share_receive

import com.kintmin.domain.audio_track.usecase.UpdatePlaylistIdOnDownloadUseCase
import com.kintmin.domain.playlist.model.DownloadTargetPlaylists
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.domain.playlist.usecase.AddNewPlaylistUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FileShareReceiveViewModelTest {

    private val updatePlaylistIdOnDownload = mockk<UpdatePlaylistIdOnDownloadUseCase> {
        coEvery { this@mockk(any()) } returns Result.success(Unit)
    }
    private val addNewPlaylist = mockk<AddNewPlaylistUseCase> {
        coEvery { this@mockk(any(), any()) } returns Result.success(30)
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `비밀로 만들면 비밀 플레이리스트로 만들어 받을 곳으로 삼는다`() = runTest {
        val viewModel = FileShareReceiveViewModel(
            fetchDownloadTargetPlaylistsFlowUseCase = mockk {
                every { this@mockk() } returns flowOf(DownloadTargetPlaylists(targetId = null, selectable = emptyList()))
            },
            fetchSecretModeEnabledFlowUseCase = mockk { every { this@mockk() } returns MutableStateFlow(true) },
            fileShareServerController = mockk { every { isRunning } returns MutableStateFlow(false) },
            updatePlaylistIdOnDownloadUseCase = updatePlaylistIdOnDownload,
            addNewPlaylistUseCase = addNewPlaylist,
        )

        viewModel.sendIntent(FileShareReceiveIntent.OnCreatePlaylistIdOnDownload("새 목록", PlaylistType.SECRET))

        coVerify { addNewPlaylist("새 목록", PlaylistType.SECRET) }
        coVerify { updatePlaylistIdOnDownload(30) }
    }
}
