package com.kintmin.presentation.ui.audio_add

import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.audio_media.usecase.FetchRecentAudioMediaFlowUseCase
import com.kintmin.domain.audio_media.usecase.RegisterDeviceAudioUseCase
import com.kintmin.domain.audio_media.usecase.FetchDeviceAudioFoldersUseCase
import com.kintmin.domain.audio_media.usecase.FetchPickedFolderAudioUseCase
import com.kintmin.domain.audio_media.model.DeviceAudioFolder
import com.kintmin.domain.audio_media.model.DeviceAudioRegistration
import com.kintmin.domain.audio_media.usecase.RecentAudioMedia
import com.kintmin.domain.audio_track.usecase.GetFirstLandedPlaylistUseCase
import com.kintmin.domain.playlist.usecase.AddNewPlaylistUseCase
import com.kintmin.domain.playlist.model.DownloadTargetPlaylists
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.presentation.testPlaylist
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.datetime.LocalDateTime
import com.kintmin.domain.audio_media.model.AudioFile
import io.mockk.verify
import com.kintmin.presentation.port.playback.PlaybackController
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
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

@OptIn(ExperimentalCoroutinesApi::class)
class AudioAddViewModelTest {

    private val files = listOf("content://a", "content://b", "content://c")
    private val registerAudio = mockk<RegisterDeviceAudioUseCase>()
    private val playbackController = mockk<PlaybackController>(relaxed = true)
    private val fetchFolders = mockk<FetchDeviceAudioFoldersUseCase>()
    private val fetchPickedFolder = mockk<FetchPickedFolderAudioUseCase>()
    private val getFirstLandedPlaylist = mockk<GetFirstLandedPlaylistUseCase>()
    private val addNewPlaylist = mockk<AddNewPlaylistUseCase> {
        coEvery { this@mockk(any(), any()) } returns Result.success(30)
    }
    private val fetchRecent = mockk<FetchRecentAudioMediaFlowUseCase> {
        every { this@mockk(any()) } returns flowOf(RecentAudioMedia(emptyList(), emptyList(), emptyList(), emptyList()))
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
        fetchSecretModeEnabledFlowUseCase = mockk { every { this@mockk() } returns MutableStateFlow(true) },
        registerDeviceAudioUseCase = registerAudio,
        fetchDeviceAudioFoldersUseCase = fetchFolders,
        fetchPickedFolderAudioUseCase = fetchPickedFolder,
        getFirstLandedPlaylistUseCase = getFirstLandedPlaylist,
        addNewPlaylistUseCase = addNewPlaylist,
        playbackController = playbackController,
    )

    @Test
    fun `최근 곡이 오기 전에는 빈 목록이 아니라 불러오는 중이다`() = runTest(UnconfinedTestDispatcher()) {
        val recent = MutableSharedFlow<RecentAudioMedia>()
        every { fetchRecent(any()) } returns recent
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect {} }

        assertNull(viewModel.uiState.value.recentlyAddedList)
        recent.emit(RecentAudioMedia(emptyList(), emptyList(), emptyList(), emptyList()))
        assertEquals(emptyList<RecentAudioMediaUiState>(), viewModel.uiState.value.recentlyAddedList)
    }

    @Test
    fun `화면이 구독하기 전에 최근 곡을 읽기 시작한다`() = runTest(UnconfinedTestDispatcher()) {
        every { fetchRecent(any()) } returns flowOf(RecentAudioMedia(emptyList(), emptyList(), emptyList(), emptyList()))

        assertEquals(emptyList<RecentAudioMediaUiState>(), viewModel().uiState.value.recentlyAddedList)
    }

    @Test
    fun `폴더를 고르면 그 폴더의 음원을 고른 곳에 등록하고 결과를 나눠 알린다`() = runTest(UnconfinedTestDispatcher()) {
        coEvery { fetchFolders() } returns Result.success(listOf(DeviceAudioFolder("Music/봄", files)))
        coEvery { registerAudio("content://a", 7, false) } returns Result.success(DeviceAudioRegistration.Added(mockk()))
        val relinked = AudioMedia(
            id = 5, source = "", name = "", artist = "", description = "", audioDuration = null,
            audioFile = AudioFile.Device("content://b"), imageFileFullPath = null,
            createdTime = LocalDateTime(2026, 1, 1, 0, 0),
        )
        coEvery { registerAudio("content://b", 7, false) } returns Result.success(DeviceAudioRegistration.Relinked(relinked))
        coEvery { registerAudio("content://c", 7, false) } returns Result.success(DeviceAudioRegistration.AlreadyExists)
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect {} }
        val events = mutableListOf<AudioAddEvent>()
        backgroundScope.launch { viewModel.eventFlow.collect { events += it } }

        viewModel.sendIntent(AudioAddIntent.OnDeviceAudioPermissionGranted)
        assertEquals(listOf(DeviceFolderUiState("Music/봄", 3)), viewModel.uiState.value.deviceFolderList)
        viewModel.sendIntent(AudioAddIntent.OnSelectDeviceFolder("Music/봄"))
        assertEquals(false, viewModel.uiState.value.isImportBottomSheetVisible)
        viewModel.sendIntent(AudioAddIntent.OnSelectImportPlaylist(7))

        coVerify(exactly = 0) { registerAudio(any(), any(), true) }
        verify { playbackController.tryReplaceMediaItem(5, any()) }
        val message = (events.single() as AudioAddEvent.ShowToast).message
        listOf(ADDED, RELINKED, SKIPPED).forEach { assertTrue(it in message) }
    }

    @Test
    fun `기기에 음원이 없어도 시트를 열고 파일을 직접 고르면 시트를 닫고 선택기를 연다`() = runTest(UnconfinedTestDispatcher()) {
        coEvery { fetchFolders() } returns Result.success(emptyList())
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect {} }
        val events = mutableListOf<AudioAddEvent>()
        backgroundScope.launch { viewModel.eventFlow.collect { events += it } }

        viewModel.sendIntent(AudioAddIntent.OnDeviceAudioPermissionGranted)
        assertEquals(true, viewModel.uiState.value.isImportBottomSheetVisible)
        viewModel.sendIntent(AudioAddIntent.OnClickImportAudio)

        assertEquals(false, viewModel.uiState.value.isImportBottomSheetVisible)
        assertEquals(listOf<AudioAddEvent>(AudioAddEvent.LaunchAudioFilePicker), events)
    }

    @Test
    fun `고른 폴더의 음원을 고른 곳에 하나씩 복사로 들이며 진행을 보인다`() = runTest(UnconfinedTestDispatcher()) {
        coEvery { fetchPickedFolder("folder") } returns Result.success(listOf("a", "b"))
        val gate = CompletableDeferred<Result<DeviceAudioRegistration>>()
        coEvery { registerAudio("a", 7, true) } coAnswers { gate.await() }
        coEvery { registerAudio("b", 7, true) } returns Result.success(DeviceAudioRegistration.AlreadyExists)
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect {} }
        val events = mutableListOf<AudioAddEvent>()
        backgroundScope.launch { viewModel.eventFlow.collect { events += it } }

        viewModel.sendIntent(AudioAddIntent.OnClickOpenImportSheet)
        viewModel.sendIntent(AudioAddIntent.OnClickImportFolder)
        assertEquals(false, viewModel.uiState.value.isImportBottomSheetVisible)
        viewModel.sendIntent(AudioAddIntent.OnAudioFolderSelected("folder"))
        viewModel.sendIntent(AudioAddIntent.OnSelectImportPlaylist(7))
        assertEquals(ImportProgress(doneCount = 0, totalCount = 2), viewModel.uiState.value.importProgress)

        gate.complete(Result.success(DeviceAudioRegistration.Added(mockk())))

        assertNull(viewModel.uiState.value.importProgress)
        assertEquals(AudioAddEvent.LaunchAudioFolderPicker, events.first())
        assertTrue(events.last() is AudioAddEvent.ShowToast)
    }

    @Test
    fun `고른 폴더에 음원이 없으면 받을 곳을 묻지 않고 알린다`() = runTest(UnconfinedTestDispatcher()) {
        coEvery { fetchPickedFolder("folder") } returns Result.success(emptyList())
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect {} }
        val events = mutableListOf<AudioAddEvent>()
        backgroundScope.launch { viewModel.eventFlow.collect { events += it } }

        viewModel.sendIntent(AudioAddIntent.OnAudioFolderSelected("folder"))

        assertEquals(false, viewModel.uiState.value.isImportPlaylistBottomSheetVisible)
        assertTrue(events.single() is AudioAddEvent.ShowToast)
    }

    @Test
    fun `들일 곳으로 새로 만든 플레이리스트에 곡을 들인다`() = runTest(UnconfinedTestDispatcher()) {
        coEvery { registerAudio("content://a", 30, true) } returns Result.success(DeviceAudioRegistration.Added(mockk()))
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect {} }

        viewModel.sendIntent(AudioAddIntent.OnAudioFilesSelected(listOf("content://a")))
        viewModel.sendIntent(AudioAddIntent.OnCreateImportPlaylist("새 목록", PlaylistType.SECRET))

        assertEquals(false, viewModel.uiState.value.isImportPlaylistBottomSheetVisible)
        coVerify { addNewPlaylist("새 목록", PlaylistType.SECRET) }
        coVerify { registerAudio("content://a", 30, true) }
    }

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
        val firstFileGate = CompletableDeferred<Result<DeviceAudioRegistration>>()
        coEvery { registerAudio("content://a", 7, true) } coAnswers { firstFileGate.await() }
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect {} }
        val events = mutableListOf<AudioAddEvent>()
        backgroundScope.launch { viewModel.eventFlow.collect { events += it } }

        viewModel.sendIntent(AudioAddIntent.OnAudioFilesSelected(files))
        viewModel.sendIntent(AudioAddIntent.OnSelectImportPlaylist(7))
        viewModel.sendIntent(AudioAddIntent.OnClickCancelImport)
        assertEquals(ImportProgress(doneCount = 0, totalCount = 3, isCancelRequested = true), viewModel.uiState.value.importProgress)

        firstFileGate.complete(Result.success(DeviceAudioRegistration.Added(mockk())))

        coVerify(exactly = 1) { registerAudio(any(), any(), any()) }
        assertNull(viewModel.uiState.value.importProgress)
        assertTrue((events.single() as AudioAddEvent.ShowToast).message.contains("1"))
    }

    @Test
    fun `고른 파일로 끊긴 곡을 다시 이으면 재생 큐의 곡도 바꾸고 이었다고 알린다`() = runTest(UnconfinedTestDispatcher()) {
        val relinked = AudioMedia(
            id = 5, source = "", name = "", artist = "", description = "", audioDuration = null,
            audioFile = AudioFile.Device("content://a"), imageFileFullPath = null,
            createdTime = LocalDateTime(2026, 1, 1, 0, 0),
        )
        coEvery { registerAudio("content://a", 7, true) } returns Result.success(DeviceAudioRegistration.Relinked(relinked))
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect {} }
        val events = mutableListOf<AudioAddEvent>()
        backgroundScope.launch { viewModel.eventFlow.collect { events += it } }

        viewModel.sendIntent(AudioAddIntent.OnAudioFilesSelected(listOf("content://a")))
        viewModel.sendIntent(AudioAddIntent.OnSelectImportPlaylist(7))

        verify { playbackController.tryReplaceMediaItem(5, any()) }
        val message = (events.single() as AudioAddEvent.ShowToast).message
        assertTrue(RELINKED in message)
        assertFalse(ADDED in message)
    }

    @Test
    fun `가져오는 동안에는 파일 선택기를 다시 열지 않는다`() = runTest(UnconfinedTestDispatcher()) {
        coEvery { registerAudio(any(), any(), any()) } coAnswers { CompletableDeferred<Result<DeviceAudioRegistration>>().await() }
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

    private companion object {
        const val ADDED = "가져왔"
        const val RELINKED = "다시 이었"
        const val SKIPPED = "건너뛰었"
    }
}
