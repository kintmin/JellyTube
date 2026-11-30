package com.kintmin.presentation.ui.setting.backup_restore_select

import com.kintmin.domain.backup.model.BackupFolderUnavailableException
import com.kintmin.domain.backup.model.FolderBackup
import com.kintmin.domain.backup.usecase.FetchFolderBackupsUseCase
import com.kintmin.presentation.ui.setting.backup_restore.BackupFileItem
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingBackupRestoreSelectViewModelTest {

    private val newest = FolderBackup("JellyTube_20261128_b.json.gz", LocalDate(2026, 11, 28))
    private val legacy = FolderBackup("jellytube-backup.json.gz", null)
    private val find = mockk<FetchFolderBackupsUseCase> {
        coEvery { this@mockk(any()) } returns Result.success(listOf(newest, legacy))
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun resumed() = SettingBackupRestoreSelectViewModel(find).apply {
        sendIntent(SettingBackupRestoreSelectIntent.OnResume)
    }

    @Test
    fun `최근 것부터 날짜로 부르고 파일 이름을 함께 둔다`() {
        assertEquals(
            SettingBackupRestoreSelectUiState.Loaded(
                listOf(
                    BackupFileItem(newest.fileName, "2026년 11월 28일 백업"),
                    BackupFileItem(legacy.fileName, "이전 버전의 백업"),
                ),
            ),
            resumed().uiState.value,
        )
    }

    @Test
    fun `돌아오면 그새 바뀐 폴더를 다시 읽는다`() {
        val viewModel = resumed()
        coEvery { find(any()) } returns Result.success(listOf(legacy))

        viewModel.sendIntent(SettingBackupRestoreSelectIntent.OnResume)

        assertEquals(
            SettingBackupRestoreSelectUiState.Loaded(listOf(BackupFileItem(legacy.fileName, "이전 버전의 백업"))),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `폴더를 읽지 못하면 이유를 보인다`() {
        coEvery { find(any()) } returns Result.failure(BackupFolderUnavailableException())

        assertEquals(
            SettingBackupRestoreSelectUiState.Failed("백업 폴더에 접근할 수 없습니다. 폴더를 다시 지정해 주세요."),
            resumed().uiState.value,
        )
    }

    @Test
    fun `고른 백업을 미리 보러 간다`() = runTest {
        val viewModel = resumed()

        viewModel.sendIntent(SettingBackupRestoreSelectIntent.OnClickBackup(legacy.fileName))

        assertEquals(SettingBackupRestoreSelectEvent.NavigateToRestorePreview(legacy.fileName), viewModel.eventFlow.first())
    }
}
