package com.kintmin.presentation.ui.data_migration_receive

import com.kintmin.domain.audio_media.model.DownloadFailureCause
import com.kintmin.domain.audio_media.usecase.CleanupAnomalousDataUseCase
import com.kintmin.domain.device_transfer.model.MigrationChoice
import com.kintmin.domain.device_transfer.model.MigrationDeclinedException
import com.kintmin.domain.device_transfer.model.MigrationEndpoint
import com.kintmin.domain.device_transfer.model.MigrationFailure
import com.kintmin.domain.device_transfer.model.MigrationFailureReason
import com.kintmin.domain.device_transfer.model.MigrationPairRejectedException
import com.kintmin.domain.device_transfer.model.MigrationPreview
import com.kintmin.domain.device_transfer.model.MigrationPreviewPlaylist
import com.kintmin.domain.device_transfer.model.MigrationProgress
import com.kintmin.domain.device_transfer.model.MigrationSessionExpiredException
import com.kintmin.domain.device_transfer.model.MigrationSourceBusyException
import com.kintmin.domain.device_transfer.model.MigrationSourceClosedException
import com.kintmin.domain.device_transfer.model.MigrationStage
import com.kintmin.domain.device_transfer.model.MigrationSummary
import com.kintmin.domain.device_transfer.usecase.ClearMigrationStagingUseCase
import com.kintmin.domain.device_transfer.usecase.ImportMigrationDataUseCase
import com.kintmin.domain.device_transfer.usecase.PairMigrationSourceUseCase
import com.kintmin.domain.device_transfer.usecase.ReceiveMigrationDataUseCase
import com.kintmin.domain.playlist.model.DownloadTargetPlaylists
import com.kintmin.domain.playlist.model.Playlist
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.domain.playlist.usecase.AddNewPlaylistUseCase
import com.kintmin.domain.playlist.usecase.FetchDownloadTargetPlaylistsFlowUseCase
import com.kintmin.presentation.port.background_work.MigrationReceiveKeepAlive
import com.kintmin.presentation.app_scope.SecretModeRunner
import com.kintmin.presentation.port.local_network.MigrationSourceDiscovery
import com.kintmin.presentation.port.background_work.RunningTaskMonitor
import com.kintmin.presentation.port.local_network.MigrationSource
import com.kintmin.presentation.port.background_work.RunningTask
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import io.mockk.verifyOrder
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DataMigrationReceiveViewModelTest {

    private val endpoint = MigrationEndpoint("192.168.0.2", 52847)
    private val source = MigrationSource(name = "Galaxy S24", isCompatible = true)
    private val discovery = mockk<MigrationSourceDiscovery> {
        coEvery { discover() } returns listOf(source)
        coEvery { resolve(source) } returns endpoint
    }
    private val pair = mockk<PairMigrationSourceUseCase> {
        coEvery { this@mockk(endpoint, "123456") } returns Result.success("token")
    }
    private val import = mockk<ImportMigrationDataUseCase>()
    private val cleanup = mockk<CleanupAnomalousDataUseCase> {
        coEvery { this@mockk() } returns Result.success(0)
    }
    private val clearStaging = mockk<ClearMigrationStagingUseCase> {
        coEvery { this@mockk() } returns Result.success(Unit)
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private val monitor = mockk<RunningTaskMonitor> {
        coEvery { runningTasks() } returns emptyMap()
    }

    private val downloadTargets = mockk<FetchDownloadTargetPlaylistsFlowUseCase> {
        every { this@mockk() } returns flowOf(DownloadTargetPlaylists(targetId = null, selectable = emptyList()))
    }

    private val secretModeRunner = mockk<SecretModeRunner>(relaxUnitFun = true)

    private val addNewPlaylist = mockk<AddNewPlaylistUseCase> {
        coEvery { this@mockk(any(), any()) } returns Result.success(30)
    }

    private fun viewModel() = DataMigrationReceiveViewModel(
        discovery,
        pair,
        ReceiveMigrationDataUseCase(cleanup, import),
        clearStaging,
        monitor,
        PassThroughKeepAlive,
        downloadTargets,
        addNewPlaylist,
        secretModeRunner,
        mockk { every { this@mockk() } returns MutableStateFlow(true) },
    )

    private fun DataMigrationReceiveViewModel.connect(code: String = "123456") {
        sendIntent(DataMigrationReceiveIntent.OnClickSearch)
        sendIntent(DataMigrationReceiveIntent.OnChangeCode(code))
        sendIntent(DataMigrationReceiveIntent.OnClickConnect)
    }

    private fun summary(vararg failures: MigrationFailure) = MigrationSummary(3, 1, 0, failures.toList())

    @Test
    fun `확인 화면에서 고른 합치기와 담을 곳이 그대로 넘어간다`() {
        val preview = MigrationPreview(
            newAudioMediaCount = 5,
            playlists = listOf(
                MigrationPreviewPlaylist(14, "운동할 때", 3, isSecret = false, isConflicting = true),
                MigrationPreviewPlaylist(15, "나만 듣는 곡", 2, isSecret = true, isConflicting = false),
            ),
            needsAudioMediaDestination = true,
        )
        every { downloadTargets() } returns flowOf(
            DownloadTargetPlaylists(targetId = 2, selectable = listOf(playlist(2, "미분류"), playlist(9, "받은 곡"))),
        )
        var choice: MigrationChoice? = null
        coEvery { import(endpoint, "token", any(), any()) } coAnswers {
            choice = arg<suspend (MigrationPreview) -> MigrationChoice?>(3)(preview)
            Result.success(summary())
        }
        val viewModel = viewModel()

        viewModel.connect()

        val phase = viewModel.uiState.value.phase as DataMigrationReceivePhase.Confirming
        assertEquals(5, phase.newAudioMediaCount)
        assertEquals(1, phase.secretPlaylistCount)
        // 기본은 따로 만들기다.
        assertTrue(phase.conflictingPlaylists.none { it.isMerging })
        assertEquals(2, phase.destinationPlaylistId)

        viewModel.sendIntent(DataMigrationReceiveIntent.OnToggleMergePlaylist(14))
        viewModel.sendIntent(DataMigrationReceiveIntent.OnSelectDestinationPlaylist(9))
        viewModel.sendIntent(DataMigrationReceiveIntent.OnClickStartReceive)

        assertEquals(setOf(14), choice?.mergingPlaylistSourceIds)
        assertEquals(9, choice?.audioMediaDestinationPlaylistId)
    }

    @Test
    fun `확인 화면에서 새로 만든 플레이리스트가 담을 곳이 된다`() {
        val preview = MigrationPreview(newAudioMediaCount = 1, playlists = emptyList(), needsAudioMediaDestination = true)
        every { downloadTargets() } returns flowOf(
            DownloadTargetPlaylists(targetId = 2, selectable = listOf(playlist(2, "미분류"))),
        )
        var choice: MigrationChoice? = null
        coEvery { import(endpoint, "token", any(), any()) } coAnswers {
            choice = arg<suspend (MigrationPreview) -> MigrationChoice?>(3)(preview)
            Result.success(summary())
        }
        val viewModel = viewModel()
        viewModel.connect()

        viewModel.sendIntent(DataMigrationReceiveIntent.OnCreateDestinationPlaylist("받은 곡", PlaylistType.SECRET))
        coVerify { addNewPlaylist("받은 곡", PlaylistType.SECRET) }
        val phase = viewModel.uiState.value.phase as DataMigrationReceivePhase.Confirming
        assertEquals(listOf("미분류", "받은 곡"), phase.destinationCandidates.map { it.name })
        viewModel.sendIntent(DataMigrationReceiveIntent.OnClickStartReceive)

        assertEquals(30, choice?.audioMediaDestinationPlaylistId)
    }

    @Test
    fun `프로젝트와 함께 온 곡은 비밀 플레이리스트에 담을 수 없다`() {
        val preview = MigrationPreview(newAudioMediaCount = 1, playlists = emptyList(), needsAudioMediaDestination = true)
        every { downloadTargets() } returns flowOf(
            DownloadTargetPlaylists(targetId = 9, selectable = listOf(playlist(2, "운동할 때"), playlist(9, "비밀", PlaylistType.SECRET))),
        )
        fun confirming(preview: MigrationPreview): DataMigrationReceivePhase.Confirming {
            coEvery { import(endpoint, "token", any(), any()) } coAnswers {
                arg<suspend (MigrationPreview) -> MigrationChoice?>(3)(preview)
                Result.success(summary())
            }
            return viewModel().apply { connect() }.uiState.value.phase as DataMigrationReceivePhase.Confirming
        }

        assertEquals(9, confirming(preview).destinationPlaylistId)

        val withProject = confirming(preview.copy(allowsSecretDestination = false))
        assertEquals(listOf(2), withProject.destinationCandidates.map { it.id })
        // 고르지 않으면 미분류로 간다.
        assertNull(withProject.destinationPlaylistId)
    }

    private val secretPreview = MigrationPreview(
        newAudioMediaCount = 2,
        playlists = listOf(MigrationPreviewPlaylist(15, "나만 듣는 곡", 2, isSecret = true, isConflicting = false)),
        needsAudioMediaDestination = false,
        receiveBytesWithSecret = 3_000_000,
        receiveBytesWithoutSecret = 1_000_000,
        availableStorageBytes = 2_000_000,
    )

    /** 비밀이 든 전송을 확인 화면까지 끌고 와 받는 사람이 고른 것을 돌려준다. */
    private fun confirmSecretTransfer(): Pair<DataMigrationReceiveViewModel, () -> MigrationChoice?> {
        var choice: MigrationChoice? = null
        coEvery { import(endpoint, "token", any(), any()) } coAnswers {
            val answer = arg<suspend (MigrationPreview) -> MigrationChoice?>(3)(secretPreview)
            choice = answer
            if (answer == null) Result.failure(MigrationDeclinedException()) else Result.success(summary())
        }
        val viewModel = viewModel()
        viewModel.connect()
        return viewModel to { choice }
    }

    @Test
    fun `받을 용량은 비밀을 받을지에 따라 바뀌고 남은 공간보다 크면 모자라다고 알린다`() {
        val (viewModel, _) = confirmSecretTransfer()

        val withoutSecret = viewModel.uiState.value.phase as DataMigrationReceivePhase.Confirming
        assertEquals(1L, withoutSecret.receiveMegabytes)
        assertFalse(withoutSecret.isStorageShort)

        viewModel.sendIntent(DataMigrationReceiveIntent.OnToggleAcceptSecret(true))

        val withSecret = viewModel.uiState.value.phase as DataMigrationReceivePhase.Confirming
        assertEquals(3L, withSecret.receiveMegabytes)
        assertTrue(withSecret.isStorageShort)
        assertEquals(2L, withSecret.availableMegabytes)
    }

    @Test
    fun `비밀은 기본으로 받지 않고 그 선택이 그대로 넘어간다`() {
        val (viewModel, choice) = confirmSecretTransfer()

        val phase = viewModel.uiState.value.phase as DataMigrationReceivePhase.Confirming
        assertFalse(phase.acceptsSecret)

        viewModel.sendIntent(DataMigrationReceiveIntent.OnClickStartReceive)

        assertEquals(false, choice()?.includesSecret)
        assertEquals(0, (viewModel.uiState.value.phase as DataMigrationReceivePhase.Finished).secretPlaylistCount)
    }

    @Test
    fun `비밀을 함께 받아도 비밀모드를 켜지 않고 몇 개가 들어왔는지만 알린다`() {
        val (viewModel, choice) = confirmSecretTransfer()

        viewModel.sendIntent(DataMigrationReceiveIntent.OnToggleAcceptSecret(true))
        viewModel.sendIntent(DataMigrationReceiveIntent.OnClickStartReceive)

        assertEquals(true, choice()?.includesSecret)
        val phase = viewModel.uiState.value.phase as DataMigrationReceivePhase.Finished
        assertEquals(1, phase.secretPlaylistCount)
        verify(exactly = 0) { secretModeRunner.start(any(), any()) }
    }

    @Test
    fun `쓰던 비밀모드가 켜져 있으면 받기를 시작할 때 시계를 멈추고 끝나면 다시 감는다`() {
        // 받는 중에 비밀모드가 꺼지면 화면 스택이 메인까지 걷혀 받기가 통째로 끊긴다.
        val (viewModel, _) = confirmSecretTransfer()
        // 확인 화면에서 고르는 동안에는 시계가 흐른다.
        verify(exactly = 0) { secretModeRunner.pause() }

        viewModel.sendIntent(DataMigrationReceiveIntent.OnClickStartReceive)

        assertTrue(viewModel.uiState.value.phase is DataMigrationReceivePhase.Finished)
        verifyOrder {
            secretModeRunner.pause()
            secretModeRunner.resume()
        }
    }

    @Test
    fun `받기가 멈춰도 멈춰 둔 시계를 다시 감는다`() {
        coEvery { import(endpoint, "token", any(), any()) } returns Result.failure(IllegalStateException("끊김"))
        val viewModel = viewModel()

        viewModel.connect()

        assertTrue(viewModel.uiState.value.phase is DataMigrationReceivePhase.Interrupted)
        verify { secretModeRunner.resume() }
    }

    @Test
    fun `확인 화면에서는 화면을 켜 두고 나갈 때 묻는다`() {
        val (viewModel, _) = confirmSecretTransfer()

        val state = viewModel.uiState.value
        // 사람이 고르는 동안 화면이 꺼지면 연결이 끊긴다.
        assertTrue(state.isRunning)
        assertEquals(DataMigrationExitConfirmation.StopConfirming, state.exitConfirmation)
    }

    @Test
    fun `확인 화면에서 나가면 받지 않기로 알리고 임시 파일을 지운다`() = runTest {
        // 취소로 끊으면 confirm 이 답을 돌려주지 못해 보내는 기기에 알릴 수 없다 — 그쪽은 토큰을
        // 쥔 채 남고 새 코드를 받기 전에는 다시 연결되지 않는다.
        var declined = false
        coEvery { import(endpoint, "token", any(), any()) } coAnswers {
            val answer = arg<suspend (MigrationPreview) -> MigrationChoice?>(3)(secretPreview)
            declined = answer == null
            if (answer == null) Result.failure(MigrationDeclinedException()) else Result.success(summary())
        }
        val viewModel = viewModel()
        viewModel.connect()

        viewModel.sendIntent(DataMigrationReceiveIntent.OnConfirmExit)

        assertTrue(declined)
        assertEquals(DataMigrationReceiveEvent.NavigateToBack, viewModel.eventFlow.first())
        coVerify(exactly = 1) { clearStaging() }
    }

    @Test
    fun `확인 화면에서 받지 않기를 고르면 코드 입력으로 돌아간다`() {
        coEvery { import(endpoint, "token", any(), any()) } coAnswers {
            val confirm = arg<suspend (MigrationPreview) -> MigrationChoice?>(3)
            val answer = confirm(MigrationPreview(1, emptyList(), needsAudioMediaDestination = false))
            if (answer == null) Result.failure(MigrationDeclinedException()) else Result.success(summary())
        }
        val viewModel = viewModel()

        viewModel.connect()
        viewModel.sendIntent(DataMigrationReceiveIntent.OnDeclineReceive)

        assertEquals(DataMigrationReceivePhase.CodeInput(), viewModel.uiState.value.phase)
        assertTrue(viewModel.uiState.value.stages.isEmpty())
    }

    private fun playlist(id: Int, name: String, type: PlaylistType = PlaylistType.USER) = mockk<Playlist> {
        every { this@mockk.id } returns id
        every { this@mockk.name } returns name
        every { this@mockk.type } returns type
    }

    @Test
    fun `다른 작업이 돌고 있으면 찾지 않고 남은 작업을 보여 준다`() {
        val running = mapOf(RunningTask.LYRICS_VARIANT to 1)
        coEvery { monitor.runningTasks() } returns running
        val viewModel = viewModel()

        viewModel.sendIntent(DataMigrationReceiveIntent.OnClickSearch)

        assertEquals(DataMigrationReceivePhase.Blocked(running), viewModel.uiState.value.phase)
        coVerify(exactly = 0) { discovery.discover() }
    }

    @Test
    fun `기기를 못 찾으면 NotFound 다`() {
        coEvery { discovery.discover() } returns emptyList()
        val viewModel = viewModel()

        viewModel.sendIntent(DataMigrationReceiveIntent.OnClickSearch)

        assertEquals(DataMigrationReceivePhase.NotFound, viewModel.uiState.value.phase)
    }

    @Test
    fun `한 대만 찾으면 고르지 않고 그 기기의 코드를 입력받는다`() {
        val viewModel = viewModel()

        viewModel.sendIntent(DataMigrationReceiveIntent.OnClickSearch)

        assertEquals(DataMigrationReceivePhase.CodeInput(), viewModel.uiState.value.phase)
        assertEquals(source, viewModel.uiState.value.source)
    }

    @Test
    fun `여러 대를 찾으면 고른 기기에만 연결한다`() {
        val other = MigrationSource(name = "Pixel 9", isCompatible = true)
        val otherEndpoint = MigrationEndpoint("192.168.0.3", 52847)
        coEvery { discovery.discover() } returns listOf(source, other)
        coEvery { discovery.resolve(other) } returns otherEndpoint
        coEvery { pair(otherEndpoint, "123456") } returns Result.failure(MigrationPairRejectedException())
        val viewModel = viewModel()

        viewModel.sendIntent(DataMigrationReceiveIntent.OnClickSearch)
        assertEquals(DataMigrationReceivePhase.SelectSource(listOf(source, other)), viewModel.uiState.value.phase)

        viewModel.sendIntent(DataMigrationReceiveIntent.OnSelectSource(other))
        viewModel.sendIntent(DataMigrationReceiveIntent.OnChangeCode("123456"))
        viewModel.sendIntent(DataMigrationReceiveIntent.OnClickConnect)

        assertEquals(other, viewModel.uiState.value.source)
        coVerify(exactly = 0) { discovery.resolve(source) }
        coVerify(exactly = 1) { pair(otherEndpoint, "123456") }
    }

    @Test
    fun `버전이 다른 기기는 한 대뿐이어도 고를 수 없다`() {
        val outdated = MigrationSource(name = "Pixel 9", isCompatible = false)
        coEvery { discovery.discover() } returns listOf(outdated)
        val viewModel = viewModel()

        viewModel.sendIntent(DataMigrationReceiveIntent.OnClickSearch)
        viewModel.sendIntent(DataMigrationReceiveIntent.OnSelectSource(outdated))

        assertEquals(DataMigrationReceivePhase.SelectSource(listOf(outdated)), viewModel.uiState.value.phase)
        coVerify(exactly = 0) { discovery.resolve(any()) }
    }

    @Test
    fun `고른 기기가 그 사이 광고를 내렸으면 NotFound 다`() {
        coEvery { discovery.resolve(source) } returns null
        val viewModel = viewModel()

        viewModel.sendIntent(DataMigrationReceiveIntent.OnClickSearch)

        assertEquals(DataMigrationReceivePhase.NotFound, viewModel.uiState.value.phase)
    }

    @Test
    fun `페어링이 거부되면 코드를 비우고 안내와 함께 다시 입력받는다`() {
        coEvery { pair(endpoint, "000000") } returns Result.failure(MigrationPairRejectedException())
        val viewModel = viewModel()

        viewModel.connect("000000")

        val phase = viewModel.uiState.value.phase
        assertTrue(phase is DataMigrationReceivePhase.CodeInput && phase.errorMessage != null)
        assertEquals("", viewModel.uiState.value.code)
    }

    @Test
    fun `코드 틀림 세션 없음 다른 기기와 연결됨을 서로 다른 안내로 다시 입력받는다`() {
        coEvery { pair(endpoint, "000000") } returns Result.failure(MigrationPairRejectedException())
        coEvery { pair(endpoint, "111111") } returns Result.failure(MigrationSourceClosedException())
        coEvery { pair(endpoint, "222222") } returns Result.failure(MigrationSourceBusyException())
        val viewModel = viewModel()

        viewModel.sendIntent(DataMigrationReceiveIntent.OnClickSearch)
        val messages = listOf("000000", "111111", "222222").map { code ->
            viewModel.sendIntent(DataMigrationReceiveIntent.OnChangeCode(code))
            viewModel.sendIntent(DataMigrationReceiveIntent.OnClickConnect)
            (viewModel.uiState.value.phase as DataMigrationReceivePhase.CodeInput).errorMessage
        }

        assertTrue(messages.all { it != null })
        assertEquals(3, messages.toSet().size)
    }

    @Test
    fun `고르는 사이 다른 기기를 다시 고르면 먼저 고른 기기의 결과는 버린다`() {
        val other = MigrationSource(name = "Pixel 9", isCompatible = true)
        val otherEndpoint = MigrationEndpoint("192.168.0.3", 52847)
        val firstResolved = CompletableDeferred<MigrationEndpoint?>()
        coEvery { discovery.discover() } returns listOf(source, other)
        // iOS 브릿지처럼 취소돼도 결과가 올 때까지 돌아오지 않는다.
        coEvery { discovery.resolve(source) } coAnswers { withContext(NonCancellable) { firstResolved.await() } }
        coEvery { discovery.resolve(other) } returns otherEndpoint
        coEvery { pair(otherEndpoint, "123456") } returns Result.failure(MigrationPairRejectedException())
        val viewModel = viewModel()
        viewModel.sendIntent(DataMigrationReceiveIntent.OnClickSearch)

        viewModel.sendIntent(DataMigrationReceiveIntent.OnSelectSource(source))
        viewModel.sendIntent(DataMigrationReceiveIntent.OnSelectSource(other))
        firstResolved.complete(endpoint)
        viewModel.sendIntent(DataMigrationReceiveIntent.OnChangeCode("123456"))
        viewModel.sendIntent(DataMigrationReceiveIntent.OnClickConnect)

        assertEquals(other, viewModel.uiState.value.source)
        coVerify(exactly = 1) { pair(otherEndpoint, "123456") }
        coVerify(exactly = 0) { pair(endpoint, any()) }
    }

    @Test
    fun `찾는 중에 다시 찾으면 앞선 찾기 결과는 버린다`() {
        val firstFound = CompletableDeferred<List<MigrationSource>>()
        coEvery { discovery.discover() } coAnswers { withContext(NonCancellable) { firstFound.await() } } andThen listOf(source)
        val viewModel = viewModel()

        viewModel.sendIntent(DataMigrationReceiveIntent.OnClickSearch)
        viewModel.sendIntent(DataMigrationReceiveIntent.OnClickSearch)
        firstFound.complete(emptyList())

        assertEquals(DataMigrationReceivePhase.CodeInput(), viewModel.uiState.value.phase)
        assertEquals(source, viewModel.uiState.value.source)
    }

    @Test
    fun `다시 받지 못한 곡은 원인과 다시 해 볼 수 있는지를 함께 보여 준다`() {
        coEvery { import(endpoint, "token", any(), any()) } returns Result.success(
            summary(
                MigrationFailure("비공개된 곡", MigrationFailureReason.REDOWNLOAD_FAILED, DownloadFailureCause.PRIVATE),
                MigrationFailure("막힌 곡", MigrationFailureReason.REDOWNLOAD_FAILED, DownloadFailureCause.FORBIDDEN),
                MigrationFailure("끊긴 곡", MigrationFailureReason.TRANSFER_FAILED),
            ),
        )
        val viewModel = viewModel()

        viewModel.connect()

        val phase = viewModel.uiState.value.phase as DataMigrationReceivePhase.Finished
        assertEquals(listOf("비공개된 곡", "막힌 곡", "끊긴 곡"), phase.failures.map { it.audioMediaName })
        assertEquals(listOf(false, true, true), phase.failures.map { it.isRetryable })
    }

    @Test
    fun `잔여물 정리 뒤 가져오고 실패한 곡을 사유와 함께 보여 준다`() {
        coEvery { import(endpoint, "token", any(), any()) } returns Result.success(
            summary(MigrationFailure("녹음", MigrationFailureReason.UNSUPPORTED_FORMAT)),
        )
        val viewModel = viewModel()

        viewModel.connect()

        coVerifyOrder {
            cleanup()
            import(endpoint, "token", any(), any())
        }
        val phase = viewModel.uiState.value.phase as DataMigrationReceivePhase.Finished
        assertEquals(listOf("녹음"), phase.failures.map { it.audioMediaName })
        assertEquals(listOf(false), phase.failures.map { it.isRetryable })
        assertTrue(viewModel.uiState.value.stages.all { it.status == DataMigrationStageStatus.DONE })
        assertEquals(DataMigrationExitConfirmation.LeaveFailures(1), viewModel.uiState.value.exitConfirmation)
    }

    @Test
    fun `모두 가져오면 묻지 않고 나갈 수 있다`() {
        coEvery { import(endpoint, "token", any(), any()) } returns Result.success(summary())
        val viewModel = viewModel()

        viewModel.connect()

        assertNull(viewModel.uiState.value.exitConfirmation)
    }

    @Test
    fun `받는 동안은 단계를 보여 주고 나가려면 묻는다`() {
        val gate = CompletableDeferred<Result<MigrationSummary>>()
        coEvery { import(endpoint, "token", any(), any()) } coAnswers {
            thirdArg<(MigrationProgress) -> Unit>()(MigrationProgress(MigrationStage.TRANSFER, 1, 3, 10, 30))
            gate.await()
        }
        val viewModel = viewModel()

        viewModel.connect()

        val state = viewModel.uiState.value
        assertTrue(state.isRunning)
        assertEquals(DataMigrationExitConfirmation.StopRunning, state.exitConfirmation)
        val transfer = state.stages.first { it.kind == DataMigrationStageKind.TRANSFER }
        assertEquals(DataMigrationStageStatus.IN_PROGRESS, transfer.status)
        assertEquals(1, transfer.doneCount)
        assertTrue(state.stages.filter { it.kind.ordinal < transfer.kind.ordinal }.all { it.status == DataMigrationStageStatus.DONE })
        gate.complete(Result.success(summary()))
    }

    @Test
    fun `멈추면 진행 중이던 단계를 실패로 두고 다시 시도는 코드 없이 이어 받는다`() {
        coEvery { import(endpoint, "token", any(), any()) } coAnswers {
            thirdArg<(MigrationProgress) -> Unit>()(MigrationProgress(MigrationStage.TRANSFER, 1, 3))
            Result.failure(IllegalStateException("끊김"))
        } coAndThen { Result.success(summary()) }
        val viewModel = viewModel()

        viewModel.connect()
        assertTrue(viewModel.uiState.value.phase is DataMigrationReceivePhase.Interrupted)
        assertEquals(
            DataMigrationStageStatus.FAILED,
            viewModel.uiState.value.stages.first { it.kind == DataMigrationStageKind.TRANSFER }.status,
        )

        viewModel.sendIntent(DataMigrationReceiveIntent.OnClickRetry)

        assertTrue(viewModel.uiState.value.phase is DataMigrationReceivePhase.Finished)
        coVerify(exactly = 1) { pair(any(), any()) }
    }

    @Test
    fun `멈춘 사이 다른 작업이 켜졌으면 받지 않고 기다렸다가 끝나면 코드 없이 이어 받는다`() {
        coEvery { import(endpoint, "token", any(), any()) } returns Result.failure(IllegalStateException("끊김"))
        val viewModel = viewModel()
        viewModel.connect()

        val running = mapOf(RunningTask.PC_FILE_SHARE to 1)
        coEvery { monitor.runningTasks() } returns running
        viewModel.sendIntent(DataMigrationReceiveIntent.OnClickRetry)

        assertEquals(DataMigrationReceivePhase.Blocked(running), viewModel.uiState.value.phase)
        coVerify(exactly = 1) { import(any(), any(), any(), any()) }

        coEvery { monitor.runningTasks() } returns emptyMap()
        coEvery { import(endpoint, "token", any(), any()) } returns Result.success(summary())
        viewModel.sendIntent(DataMigrationReceiveIntent.OnClickRetry)

        assertTrue(viewModel.uiState.value.phase is DataMigrationReceivePhase.Finished)
        coVerify(exactly = 1) { pair(any(), any()) }
    }

    @Test
    fun `세션이 끝났으면 다시 시도 대신 새 코드를 받는다`() {
        coEvery { import(endpoint, "token", any(), any()) } returns Result.failure(MigrationSessionExpiredException())
        coEvery { pair(endpoint, "654321") } returns Result.success("new-token")
        coEvery { import(endpoint, "new-token", any(), any()) } returns Result.success(summary())
        val viewModel = viewModel()
        viewModel.connect()

        val phase = viewModel.uiState.value.phase
        assertTrue(phase is DataMigrationReceivePhase.CodeInput && phase.errorMessage != null)

        viewModel.sendIntent(DataMigrationReceiveIntent.OnChangeCode("654321"))
        viewModel.sendIntent(DataMigrationReceiveIntent.OnClickConnect)

        assertTrue(viewModel.uiState.value.phase is DataMigrationReceivePhase.Finished)
        coVerify(exactly = 1) { discovery.discover() }
    }

    @Test
    fun `세션이 끝나 코드 입력으로 돌아간 뒤 나가도 임시 파일을 지운다`() = runTest {
        coEvery { import(endpoint, "token", any(), any()) } returns Result.failure(MigrationSessionExpiredException())
        val viewModel = viewModel()
        viewModel.connect()

        viewModel.sendIntent(DataMigrationReceiveIntent.OnConfirmExit)

        assertEquals(DataMigrationReceiveEvent.NavigateToBack, viewModel.eventFlow.first())
        coVerify(exactly = 1) { clearStaging() }
    }

    @Test
    fun `멈춘 상태에서 나가면 임시 파일을 지우고 끝난 뒤 나가면 지우지 않는다`() = runTest {
        coEvery { import(endpoint, "token", any(), any()) } returns Result.failure(IllegalStateException("끊김"))
        val interrupted = viewModel()
        interrupted.connect()

        interrupted.sendIntent(DataMigrationReceiveIntent.OnConfirmExit)

        assertEquals(DataMigrationReceiveEvent.NavigateToBack, interrupted.eventFlow.first())
        coVerify(exactly = 1) { clearStaging() }

        coEvery { import(endpoint, "token", any(), any()) } returns Result.success(
            summary(MigrationFailure("곡", MigrationFailureReason.TRANSFER_FAILED)),
        )
        val finished = viewModel()
        finished.connect()

        finished.sendIntent(DataMigrationReceiveIntent.OnConfirmExit)

        assertEquals(DataMigrationReceiveEvent.NavigateToBack, finished.eventFlow.first())
        coVerify(exactly = 1) { clearStaging() }
    }
}

private object PassThroughKeepAlive : MigrationReceiveKeepAlive {
    override suspend fun <T> keepAlive(block: suspend () -> T): T = block()
}
