package com.kintmin.presentation

import com.kintmin.presentation.navigation.NavigationEvent
import com.kintmin.domain.audio_media.usecase.ImportSharedAudioMediaUseCase
import com.kintmin.domain.backup.usecase.BackupIfDueUseCase
import com.kintmin.domain.device_transfer.usecase.ClearStaleMigrationStagingUseCase
import com.kintmin.domain.listening_mode.usecase.ReportAbnormalListeningModeExitUseCase
import com.kintmin.domain.playback.usecase.FetchIsPlaybackRepeatingFlowUseCase
import com.kintmin.domain.playback.usecase.FetchIsPlaybackShufflingFlowUseCase
import com.kintmin.domain.playback.usecase.FetchPlaybackPitchSemitoneFlowUseCase
import com.kintmin.domain.playback.usecase.FetchPlaybackSpeedFlowUseCase
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.domain.playlist.usecase.FetchPlaylistsByTypeUseCase
import com.kintmin.domain.secret_mode.model.SecretModeEndReason
import com.kintmin.domain.secret_mode.usecase.EndSecretModeUseCase
import com.kintmin.domain.secret_mode.usecase.FetchSecretAudioMediaIdListFlowUseCase
import com.kintmin.domain.secret_mode.usecase.FetchSecretModeEnabledFlowUseCase
import com.kintmin.log.AppLog
import com.kintmin.presentation.deeplink.DeepLinkConstants
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.port.background_work.RunningTaskMonitor
import com.kintmin.presentation.port.background_work.RunningTask
import com.kintmin.presentation.testPlaylist
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModelTest {

    private val manager = mockk<PlaybackController>(relaxed = true)
    private val importSharedAudioMediaUseCase = mockk<ImportSharedAudioMediaUseCase>(relaxed = true)
    private val isSecretModeEnabled = MutableStateFlow(false)
    private val fetchSecretModeEnabledFlowUseCase = mockk<FetchSecretModeEnabledFlowUseCase> {
        every { this@mockk() } returns isSecretModeEnabled
    }
    private val endSecretModeUseCase = mockk<EndSecretModeUseCase>(relaxed = true)
    private val fetchPlaylistsByTypeUseCase = mockk<FetchPlaylistsByTypeUseCase> {
        every { this@mockk(PlaylistType.SECRET) } returns flowOf(listOf(testPlaylist(SECRET_PLAYLIST_ID, PlaylistType.SECRET)))
        every { this@mockk(PlaylistType.SECRET_FAVORITE) } returns
            flowOf(listOf(testPlaylist(SECRET_FAVORITE_PLAYLIST_ID, PlaylistType.SECRET_FAVORITE)))
        every { this@mockk(PlaylistType.SECRET_TOTAL) } returns
            flowOf(listOf(testPlaylist(SECRET_TOTAL_PLAYLIST_ID, PlaylistType.SECRET_TOTAL)))
    }
    private val fetchSecretAudioMediaIdListFlowUseCase = mockk<FetchSecretAudioMediaIdListFlowUseCase> {
        every { this@mockk() } returns flowOf(listOf(SECRET_AUDIO_MEDIA_ID))
    }
    private val backupIfDueUseCase = mockk<BackupIfDueUseCase> {
        coEvery { this@mockk(any(), any()) } returns Result.success(null)
    }
    private val clearStaleMigrationStagingUseCase = mockk<ClearStaleMigrationStagingUseCase> {
        coEvery { this@mockk(any()) } returns Result.success(Unit)
    }
    private val runningTasks = MutableStateFlow<Map<RunningTask, Int>>(emptyMap())
    private val runningTaskMonitor = mockk<RunningTaskMonitor> {
        coEvery { runningTasks() } answers { this@AppViewModelTest.runningTasks.value }
    }
    private val reportAbnormalListeningModeExitUseCase = mockk<ReportAbnormalListeningModeExitUseCase>(relaxed = true)
    private val appLog = mockk<AppLog>(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `저장한 재생 설정은 화면을 열지 않아도 앱이 뜨면 플레이어에 건다`() {
        AppViewModel(
            playbackController = manager,
            importSharedAudioMediaUseCase = mockk(),
            ensureSystemPlaylistsUseCase = mockk(relaxed = true),
            fetchIsPlaybackRepeatingFlowUseCase = mockk { every { this@mockk() } returns flowOf(true) },
            fetchIsPlaybackShufflingFlowUseCase = mockk { every { this@mockk() } returns flowOf(true) },
            fetchPlaybackSpeedFlowUseCase = mockk { every { this@mockk() } returns flowOf(1.5f) },
            fetchPlaybackPitchSemitoneFlowUseCase = mockk { every { this@mockk() } returns flowOf(2) },
            fetchSecretModeEnabledFlowUseCase = fetchSecretModeEnabledFlowUseCase,
            endSecretModeUseCase = endSecretModeUseCase,
            fetchPlaylistsByTypeUseCase = fetchPlaylistsByTypeUseCase,
            fetchSecretAudioMediaIdListFlowUseCase = fetchSecretAudioMediaIdListFlowUseCase,
            backupIfDueUseCase = mockk(),
            clearStaleMigrationStagingUseCase = mockk(),
            reportAbnormalListeningModeExitUseCase = reportAbnormalListeningModeExitUseCase,
            runningTaskMonitor = mockk(),
            appLog = appLog,
        )

        verify { manager.setRepeatMode(true) }
        verify { manager.setShuffleMode(true) }
        verify { manager.setPlaybackSpeed(1.5f) }
        verify { manager.setPlaybackPitchSemitone(2) }
    }

    @Test
    fun `앱이 뜨면 감상모드가 보이던 중에 끝났는지 점검한다`() {
        createViewModel()

        coVerify { reportAbnormalListeningModeExitUseCase() }
    }

    @Test
    fun `공유 받은 음원을 모두 가져온 뒤 재생목록 탭으로 보낸다`() = runTest {
        val viewModel = createViewModel()

        viewModel.sendIntent(AppIntent.ImportSharedAudio(listOf("a", "b")))

        coVerify { importSharedAudioMediaUseCase("a") }
        coVerify { importSharedAudioMediaUseCase("b") }
        assertEquals(NavigationEvent.NavigateToMainPlaylistsTab, viewModel.eventFlow.first())
    }

    @Test
    fun `앱이 뜰 때 비밀모드가 꺼져 있으면 남은 비밀 다운로드 대상을 정리한다`() {
        createViewModel()

        coVerify { endSecretModeUseCase(SecretModeEndReason.APP_LAUNCH) }
    }

    @Test
    fun `비밀모드가 켜진 채 화면만 다시 뜨면 끄지 않는다`() {
        isSecretModeEnabled.value = true

        createViewModel()

        coVerify(exactly = 0) { endSecretModeUseCase(any()) }
    }

    @Test
    fun `비밀모드가 끝나면 비밀 화면을 닫게 한다`() {
        isSecretModeEnabled.value = true
        val viewModel = createViewModel(secretScreensLeft = false)
        assertFalse(viewModel.mustLeaveSecretScreens.value)

        isSecretModeEnabled.value = false

        assertTrue(viewModel.mustLeaveSecretScreens.value)
    }

    @Test
    fun `앱이 뜰 때 비밀모드가 꺼져 있으면 복원된 비밀 화면을 닫게 한다`() {
        val viewModel = createViewModel(secretScreensLeft = false)

        assertTrue(viewModel.mustLeaveSecretScreens.value)
    }

    @Test
    fun `비밀 화면을 다 걷었다고 알리기 전까지는 닫으라는 상태가 남고 다시 끝나면 또 닫게 한다`() {
        isSecretModeEnabled.value = true
        val viewModel = createViewModel(secretScreensLeft = false)
        isSecretModeEnabled.value = false

        viewModel.sendIntent(AppIntent.OnSecretScreensLeft)
        assertFalse(viewModel.mustLeaveSecretScreens.value)

        isSecretModeEnabled.value = true
        isSecretModeEnabled.value = false
        assertTrue(viewModel.mustLeaveSecretScreens.value)
    }

    @Test
    fun `비밀모드가 켜져 있으면 앱 미리보기를 가리고 끝나도 비밀 화면을 다 걷은 뒤에 푼다`() {
        val viewModel = createViewModel(secretScreensLeft = true)
        assertFalse(viewModel.mustHideAppPreview.value)

        isSecretModeEnabled.value = true
        assertTrue(viewModel.mustHideAppPreview.value)

        isSecretModeEnabled.value = false
        assertTrue(viewModel.mustHideAppPreview.value)

        viewModel.sendIntent(AppIntent.OnSecretScreensLeft)
        assertFalse(viewModel.mustHideAppPreview.value)
    }

    @Test
    fun `비밀 화면을 걷는 사이 비밀모드를 다시 켜면 앱 미리보기를 계속 가린다`() {
        isSecretModeEnabled.value = true
        val viewModel = createViewModel(secretScreensLeft = false)
        isSecretModeEnabled.value = false
        isSecretModeEnabled.value = true

        viewModel.sendIntent(AppIntent.OnSecretScreensLeft)

        assertTrue(viewModel.mustHideAppPreview.value)
    }

    @Test
    fun `비밀 화면을 다 걷기 전에는 이동을 내보내지 않는다`() = runTest {
        val viewModel = createViewModel(secretScreensLeft = false)
        val events = mutableListOf<NavigationEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.eventFlow.collect { events += it } }

        viewModel.sendIntent(AppIntent.ImportSharedAudio(listOf("a")))
        assertEquals(emptyList<NavigationEvent>(), events)

        viewModel.sendIntent(AppIntent.OnSecretScreensLeft)
        assertEquals(listOf(NavigationEvent.NavigateToMainPlaylistsTab), events)
    }

    @Test
    fun `걷기를 기다리는 사이 꺼지면 그 딥링크의 비밀 화면도 가린다`() = runTest {
        isSecretModeEnabled.value = true
        val viewModel = createViewModel(secretScreensLeft = false)
        val events = mutableListOf<NavigationEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.eventFlow.collect { events += it } }
        isSecretModeEnabled.value = false
        isSecretModeEnabled.value = true

        viewModel.sendIntent(AppIntent.HandleDeepLink(DeepLinkConstants.UrlBuilder.playlistContentScreen(SECRET_PLAYLIST_ID, null)))
        isSecretModeEnabled.value = false
        viewModel.sendIntent(AppIntent.OnSecretScreensLeft)

        assertFalse(events.any { it is NavigationEvent.NavigateToPlaylistContent })
    }

    @Test
    fun `비밀모드가 꺼져 있으면 비밀 플레이리스트 안의 곡 상세 딥링크도 따르지 않는다`() = runTest {
        val viewModel = createViewModel()
        val events = mutableListOf<NavigationEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.eventFlow.collect { events += it } }

        viewModel.sendIntent(
            AppIntent.HandleDeepLink(DeepLinkConstants.UrlBuilder.playlistAudioMediaDetailScreen(SECRET_PLAYLIST_ID, 9)),
        )

        assertFalse(events.any { it is NavigationEvent.NavigateToAudioMedia })
    }

    @Test
    fun `비밀모드가 꺼져 있으면 비밀 곡의 곡 상세·가사 딥링크를 따르지 않는다`() = runTest {
        val viewModel = createViewModel()
        val events = mutableListOf<NavigationEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.eventFlow.collect { events += it } }

        viewModel.sendIntent(AppIntent.HandleDeepLink(DeepLinkConstants.UrlBuilder.audioMediaDetailScreen(SECRET_AUDIO_MEDIA_ID)))
        viewModel.sendIntent(AppIntent.HandleDeepLink(DeepLinkConstants.UrlBuilder.lyricsViewerScreen(SECRET_AUDIO_MEDIA_ID)))
        viewModel.sendIntent(AppIntent.HandleDeepLink(DeepLinkConstants.UrlBuilder.audioMediaDetailScreen(3)))

        assertFalse(events.any { it is NavigationEvent.NavigateToAudioMedia && it.audioMediaId == SECRET_AUDIO_MEDIA_ID })
        assertFalse(events.any { it is NavigationEvent.NavigateToLyricsViewer })
        assertEquals(true, events.any { it is NavigationEvent.NavigateToAudioMedia && it.audioMediaId == 3 })
    }

    @Test
    fun `비밀모드가 꺼져 있으면 비밀 플레이리스트로 가는 딥링크를 따르지 않는다`() = runTest {
        val viewModel = createViewModel()
        val events = mutableListOf<NavigationEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.eventFlow.collect { events += it } }

        viewModel.sendIntent(AppIntent.HandleDeepLink(playlistUrl(SECRET_PLAYLIST_ID)))
        viewModel.sendIntent(AppIntent.HandleDeepLink(playlistUrl(4)))

        assertFalse(events.any { it is NavigationEvent.NavigateToPlaylistContent && it.playlistId == SECRET_PLAYLIST_ID })
        assertEquals(true, events.any { it is NavigationEvent.NavigateToPlaylistContent && it.playlistId == 4 })
    }

    @Test
    fun `우리 주소가 아니면 그 주소를 로그에 남긴다`() = runTest {
        val viewModel = createViewModel()

        viewModel.sendIntent(AppIntent.HandleDeepLink("https://example.com"))

        verify { appLog.sendDebugLog(match { it.tag == "DeepLink" && it.message.contains("https://example.com") }) }
    }

    @Test
    fun `비밀 화면이라 버린 딥링크는 버렸다는 로그를 한 줄 더 남긴다`() = runTest {
        val viewModel = createViewModel()

        viewModel.sendIntent(AppIntent.HandleDeepLink(playlistUrl(4)))
        viewModel.sendIntent(AppIntent.HandleDeepLink(playlistUrl(SECRET_PLAYLIST_ID)))

        verify(exactly = 1) { appLog.sendDebugLog(match { it.tag == "DeepLink" && it.message.contains(playlistUrl(4)) }) }
        verify(exactly = 2) {
            appLog.sendDebugLog(match { it.tag == "DeepLink" && it.message.contains(playlistUrl(SECRET_PLAYLIST_ID)) })
        }
    }

    private fun playlistUrl(playlistId: Int) = DeepLinkConstants.UrlBuilder.playlistContentScreen(playlistId)

    @Test
    fun `앱이 내려가면 오늘 백업할 때인지 확인한다`() = runTest {
        val viewModel = createViewModel()

        viewModel.sendIntent(AppIntent.OnAppBackground)

        coVerify { backupIfDueUseCase(any(), any()) }
    }

    @Test
    fun `앱이 내려가면 오래 손대지 않은 임시 파일을 비운다`() = runTest {
        val viewModel = createViewModel()

        viewModel.sendIntent(AppIntent.OnAppBackground)

        coVerify { clearStaleMigrationStagingUseCase(any()) }
    }

    /** 복원은 화면을 나가도 돌고, 이어 받기가 건너뛰기로 센 곡을 지우면 복원 전체가 실패한다. */
    @Test
    fun `복원이 도는 중에는 임시 파일을 비우지 않는다`() = runTest {
        runningTasks.value = mapOf(RunningTask.BACKUP_RESTORE to 1)
        val viewModel = createViewModel()

        viewModel.sendIntent(AppIntent.OnAppBackground)

        coVerify(exactly = 0) { clearStaleMigrationStagingUseCase(any()) }
    }

    private fun createViewModel(secretScreensLeft: Boolean = true) = AppViewModel(
        playbackController = manager,
        importSharedAudioMediaUseCase = importSharedAudioMediaUseCase,
        ensureSystemPlaylistsUseCase = mockk(relaxed = true),
        fetchIsPlaybackRepeatingFlowUseCase = mockk { every { this@mockk() } returns flowOf(false) },
        fetchIsPlaybackShufflingFlowUseCase = mockk { every { this@mockk() } returns flowOf(false) },
        fetchPlaybackSpeedFlowUseCase = mockk { every { this@mockk() } returns flowOf(1f) },
        fetchPlaybackPitchSemitoneFlowUseCase = mockk { every { this@mockk() } returns flowOf(0) },
        fetchSecretModeEnabledFlowUseCase = fetchSecretModeEnabledFlowUseCase,
        endSecretModeUseCase = endSecretModeUseCase,
        fetchPlaylistsByTypeUseCase = fetchPlaylistsByTypeUseCase,
        fetchSecretAudioMediaIdListFlowUseCase = fetchSecretAudioMediaIdListFlowUseCase,
        backupIfDueUseCase = backupIfDueUseCase,
        clearStaleMigrationStagingUseCase = clearStaleMigrationStagingUseCase,
        reportAbnormalListeningModeExitUseCase = reportAbnormalListeningModeExitUseCase,
        runningTaskMonitor = runningTaskMonitor,
        appLog = appLog,
    ).also { if (secretScreensLeft) it.sendIntent(AppIntent.OnSecretScreensLeft) }


    private companion object {
        const val SECRET_PLAYLIST_ID = 5
        const val SECRET_FAVORITE_PLAYLIST_ID = 6
        const val SECRET_TOTAL_PLAYLIST_ID = 7
        const val SECRET_AUDIO_MEDIA_ID = 9
    }
}
