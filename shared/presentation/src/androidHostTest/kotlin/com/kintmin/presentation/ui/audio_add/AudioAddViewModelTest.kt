package com.kintmin.presentation.ui.audio_add

import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.audio_media.usecase.FetchRecentAudioMediaFlowUseCase
import com.kintmin.domain.audio_media.usecase.ImportSharedAudioMediaUseCase
import com.kintmin.domain.audio_media.usecase.RecentAudioMedia
import com.kintmin.domain.audio_track.usecase.GetFirstLandedPlaylistUseCase
import com.kintmin.domain.playlist.model.DownloadTargetPlaylists
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.presentation.testPlaylist
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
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
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AudioAddViewModelTest {

    private val files = listOf("content://a", "content://b", "content://c")
    private val importAudio = mockk<ImportSharedAudioMediaUseCase>()
    private val getFirstLandedPlaylist = mockk<GetFirstLandedPlaylistUseCase>()
    private val fetchRecent = mockk<FetchRecentAudioMediaFlowUseCase> {
        every { this@mockk(any()) } returns flowOf(RecentAudioMedia(emptyList(), emptyList(), emptyList()))
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = AudioAddViewModel(
        fetchShouldInsertAtTopOnDownloadFlowUseCase = mockk { every { this@mockk() } returns flowOf(false) },
        fetchDownloadTargetPlaylistsFlowUseCase = mockk {
            every { this@mockk() } returns flowOf(
                DownloadTargetPlaylists(
                    targetId = 2,
                    selectable = listOf(
                        testPlaylist(1, PlaylistType.UNCATEGORIZED),
                        testPlaylist(2, PlaylistType.USER),
                        testPlaylist(3, PlaylistType.USER),
                    ),
                ),
            )
        },
        fetchRecentAudioMediaFlowUseCase = fetchRecent,
        updateShouldInsertAtTopOnDownloadUseCase = mockk(relaxed = true),
        updatePlaylistIdOnDownloadUseCase = mockk(relaxed = true),
        importSharedAudioMediaUseCase = importAudio,
        getFirstLandedPlaylistUseCase = getFirstLandedPlaylist,
    )

    @Test
    fun `가져오기 시트는 받을 때 담을 곳을 기본으로 골라 둔다`() = runTest(UnconfinedTestDispatcher()) {
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect {} }

        viewModel.sendIntent(AudioAddIntent.OnAudioFilesSelected(files))

        val state = viewModel.uiState.value
        assertEquals(true, state.isImportPlaylistBottomSheetVisible)
        assertEquals(listOf(2), state.selectablePlaylistList.filter { it.isSelected }.map { it.id })
    }

    @Test
    fun `멈추면 들이던 파일까지만 들이고 남은 파일은 건드리지 않는다`() = runTest(UnconfinedTestDispatcher()) {
        val firstFileGate = CompletableDeferred<Result<AudioMedia>>()
        coEvery { importAudio("content://a", 7) } coAnswers { firstFileGate.await() }
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect {} }
        val events = mutableListOf<AudioAddEvent>()
        backgroundScope.launch { viewModel.eventFlow.collect { events += it } }

        viewModel.sendIntent(AudioAddIntent.OnAudioFilesSelected(files))
        viewModel.sendIntent(AudioAddIntent.OnSelectImportPlaylist(7))
        viewModel.sendIntent(AudioAddIntent.OnClickCancelImport)
        assertEquals(ImportProgress(doneCount = 0, totalCount = 3, isCancelRequested = true), viewModel.uiState.value.importProgress)

        firstFileGate.complete(Result.success(mockk()))

        coVerify(exactly = 1) { importAudio(any(), any()) }
        assertNull(viewModel.uiState.value.importProgress)
        assertEquals(listOf(AudioAddEvent.ShowToast("가져오기를 멈췄습니다. 1개 파일을 가져왔습니다.")), events)
    }

    @Test
    fun `가져오는 동안에는 파일 선택기를 다시 열지 않는다`() = runTest(UnconfinedTestDispatcher()) {
        coEvery { importAudio(any(), any()) } coAnswers { CompletableDeferred<Result<AudioMedia>>().await() }
        val viewModel = viewModel()
        val events = mutableListOf<AudioAddEvent>()
        backgroundScope.launch { viewModel.eventFlow.collect { events += it } }

        viewModel.sendIntent(AudioAddIntent.OnAudioFilesSelected(files))
        viewModel.sendIntent(AudioAddIntent.OnSelectImportPlaylist(7))
        viewModel.sendIntent(AudioAddIntent.OnClickImportAudio)

        assertEquals(emptyList<AudioAddEvent>(), events)
    }

    @Test
    fun `최근 추가된 곡을 누르면 처음 담긴 재생목록에서 그 곡을 비춘다`() = runTest(UnconfinedTestDispatcher()) {
        coEvery { getFirstLandedPlaylist(9) } returns Result.success(testPlaylist(3, PlaylistType.USER))
        val viewModel = viewModel()
        val events = mutableListOf<AudioAddEvent>()
        backgroundScope.launch { viewModel.eventFlow.collect { events += it } }

        viewModel.sendIntent(AudioAddIntent.OnClickRecentlyAdded(9))

        assertEquals(
            listOf(AudioAddEvent.NavigateToPlaylistTrack(playlistId = 3, audioMediaId = 9, isBasePlaylist = false)),
            events,
        )
    }

    @Test
    fun `다른 폰과 옮기기는 고른 방향의 화면으로 가고 시트를 닫는다`() = runTest(UnconfinedTestDispatcher()) {
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect {} }
        val events = mutableListOf<AudioAddEvent>()
        backgroundScope.launch { viewModel.eventFlow.collect { events += it } }

        viewModel.sendIntent(AudioAddIntent.OnClickPhoneTransfer)
        assertEquals(true, viewModel.uiState.value.isPhoneTransferBottomSheetVisible)
        viewModel.sendIntent(AudioAddIntent.OnSelectPhoneTransferReceive)

        assertEquals(false, viewModel.uiState.value.isPhoneTransferBottomSheetVisible)
        assertEquals(listOf(AudioAddEvent.NavigateToDataMigrationReceive), events)
    }
}
