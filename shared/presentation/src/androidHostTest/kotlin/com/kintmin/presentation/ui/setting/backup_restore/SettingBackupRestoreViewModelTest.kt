package com.kintmin.presentation.ui.setting.backup_restore

import com.kintmin.domain.backup.model.BackupFolderUnavailableException
import com.kintmin.domain.backup.model.BackupOutcome
import com.kintmin.domain.backup.model.BackupStatus
import com.kintmin.domain.backup.model.FolderBackup
import com.kintmin.domain.backup.usecase.BackupNowUseCase
import com.kintmin.domain.backup.usecase.CountUnrestorableAudioMediasUseCase
import com.kintmin.domain.backup.usecase.FetchBackupStatusFlowUseCase
import com.kintmin.domain.backup.usecase.FetchFolderBackupsUseCase
import com.kintmin.domain.backup.usecase.RegisterBackupFolderUseCase
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingBackupRestoreViewModelTest {

    private val newest = FolderBackup("JellyTube_20261128_b.json.gz", LocalDate(2026, 11, 28))
    private val older = FolderBackup("JellyTube_20261102_a.json.gz", LocalDate(2026, 11, 2))
    private val find = mockk<FetchFolderBackupsUseCase> {
        coEvery { this@mockk(any()) } returns Result.success(listOf(newest))
    }
    private val backupNow = mockk<BackupNowUseCase> {
        coEvery { this@mockk(any()) } returns Result.success(BackupOutcome.WRITTEN)
    }
    private val register = mockk<RegisterBackupFolderUseCase> {
        coEvery { this@mockk(any(), any()) } returns Result.success(BackupOutcome.WRITTEN)
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = SettingBackupRestoreViewModel(
        fetchBackupStatusFlowUseCase = mockk<FetchBackupStatusFlowUseCase> {
            every { this@mockk() } returns flowOf(BackupStatus(null, null, null, null))
        },
        backupNowUseCase = backupNow,
        registerBackupFolderUseCase = register,
        fetchFolderBackupsUseCase = find,
        countUnrestorableAudioMediasUseCase = mockk<CountUnrestorableAudioMediasUseCase> {
            coEvery { this@mockk() } returns Result.success(3)
        },
    )

    private fun resumed() = viewModel().apply { sendIntent(SettingBackupRestoreIntent.OnResume) }

    @Test
    fun `보일 때 백업을 세고 되돌릴 수 없는 곡 수를 센다`() {
        val state = resumed().uiState.value

        assertEquals(RestoreEntry.Single(BackupFileItem(newest.fileName, "2026년 11월 28일 백업")), state.restoreEntry)
        assertEquals(3, state.unrestorableCount)
    }

    @Test
    fun `곡 수와 백업 수가 모이기 전에는 그리지 않는다`() {
        val viewModel = viewModel()
        assertFalse(viewModel.uiState.value.isFirstLoadDone)

        viewModel.sendIntent(SettingBackupRestoreIntent.OnResume)

        assertTrue(viewModel.uiState.value.isFirstLoadDone)
    }

    @Test
    fun `폴더 읽기가 늦으면 잠깐만 기다리고 그린다`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val slow = CompletableDeferred<Result<List<FolderBackup>>>()
        coEvery { find(any()) } coAnswers { slow.await() }
        val viewModel = resumed()

        assertFalse(viewModel.uiState.value.isFirstLoadDone)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isFirstLoadDone)
        assertEquals(RestoreEntry.Finding, viewModel.uiState.value.restoreEntry)
        slow.complete(Result.success(listOf(newest)))
    }

    @Test
    fun `백업이 하나뿐이면 고르지 않고 바로 미리 보러 간다`() = runTest {
        val viewModel = resumed()

        viewModel.sendIntent(SettingBackupRestoreIntent.OnClickRestore)

        assertEquals(SettingBackupRestoreEvent.NavigateToRestorePreview(newest.fileName), viewModel.eventFlow.first())
    }

    @Test
    fun `백업이 둘 이상이면 읽지 않고 고르러 간다`() = runTest {
        coEvery { find(any()) } returns Result.success(listOf(newest, older))
        val viewModel = resumed()

        viewModel.sendIntent(SettingBackupRestoreIntent.OnClickRestore)

        assertEquals(RestoreEntry.Multiple(2), viewModel.uiState.value.restoreEntry)
        assertEquals(SettingBackupRestoreEvent.NavigateToRestoreSelect, viewModel.eventFlow.first())
    }

    @Test
    fun `찾은 백업이 없으면 없다고 둔다`() {
        coEvery { find(any()) } returns Result.success(emptyList())

        assertEquals(RestoreEntry.NotFound, resumed().uiState.value.restoreEntry)
    }

    @Test
    fun `폴더를 읽지 못하면 없다고 두지 않고 이유를 보인다`() {
        coEvery { find(any()) } returns Result.failure(BackupFolderUnavailableException())

        assertEquals(
            RestoreEntry.ReadFailed("백업 폴더에 접근할 수 없습니다. 폴더를 다시 지정해 주세요."),
            resumed().uiState.value.restoreEntry,
        )
    }

    @Test
    fun `폴더를 고르면 그 폴더의 백업을 다시 센다`() {
        val viewModel = resumed()
        coEvery { find(any()) } returns Result.success(listOf(newest, older))

        viewModel.sendIntent(SettingBackupRestoreIntent.OnBackupFolderPicked("tree", "Download"))

        assertEquals(RestoreEntry.Multiple(2), viewModel.uiState.value.restoreEntry)
    }

    @Test
    fun `지금 백업하면 쓴 백업까지 다시 센다`() {
        val viewModel = resumed()
        coEvery { find(any()) } returns Result.success(listOf(newest, older))

        viewModel.sendIntent(SettingBackupRestoreIntent.OnClickBackupNow)

        assertEquals(RestoreEntry.Multiple(2), viewModel.uiState.value.restoreEntry)
    }
}
