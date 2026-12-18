package com.kintmin.presentation.ui.main

import androidx.lifecycle.SavedStateHandle
import androidx.navigation.toRoute
import com.kintmin.domain.backup.model.BackupFailureReason
import com.kintmin.domain.backup.model.BackupFolder
import com.kintmin.domain.backup.model.BackupStatus
import com.kintmin.domain.backup.usecase.FetchBackupStatusFlowUseCase
import com.kintmin.domain.backup.usecase.MarkBackupNoticeShownUseCase
import com.kintmin.presentation.ui.main.navigation.MainScreenRoute
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelNoticeTest {

    private val folder = BackupFolder("content://tree/1", "Download/JellyTube")
    private val markBackup = mockk<MarkBackupNoticeShownUseCase>(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        // 호스트 JVM 에는 Bundle 구현이 없어 실제 toRoute 는 터진다.
        mockkStatic("androidx.navigation.SavedStateHandleKt")
        every {
            any<SavedStateHandle>().toRoute(MainScreenRoute::class, any())
        } returns MainScreenRoute(MainTabItem.Playlist)
    }

    @After
    fun tearDown() {
        unmockkStatic("androidx.navigation.SavedStateHandleKt")
        Dispatchers.resetMain()
    }

    private fun viewModel(
        isBackupNoticeShown: Boolean = false,
        backupStatus: BackupStatus = BackupStatus(null, null, null, null),
    ) = MainViewModel(
        savedStateHandle = SavedStateHandle(),
        checkAppUpdateOncePerDayUseCase = mockk(),
        ignoreAppUpdateUseCase = mockk(),
        markBackupNoticeShownUseCase = markBackup,
        fetchBackupNoticeShownFlowUseCase = mockk { every { this@mockk() } returns flowOf(isBackupNoticeShown) },
        fetchBackupStatusFlowUseCase = mockk<FetchBackupStatusFlowUseCase> {
            every { this@mockk() } returns flowOf(backupStatus)
        },
        fetchLibraryEmptyFlowUseCase = mockk { every { this@mockk() } returns flowOf(false) },
    )

    @Test
    fun `백업 폴더가 없고 아직 알리지 않았으면 배너를 보인다`() {
        assertTrue(viewModel().uiState.value.isBackupNoticeVisible)
    }

    @Test
    fun `폴더가 있거나 이미 알렸으면 배너를 보이지 않는다`() {
        assertFalse(viewModel(backupStatus = BackupStatus(folder, 1_000, null, null)).uiState.value.isBackupNoticeVisible)
        assertFalse(viewModel(isBackupNoticeShown = true).uiState.value.isBackupNoticeVisible)
    }

    @Test
    fun `폴더가 있어도 접근할 수 없으면 배너를 보인다`() {
        val unavailable = BackupStatus(folder, 1_000, 2_000, BackupFailureReason.FOLDER_UNAVAILABLE)

        val state = viewModel(backupStatus = unavailable).uiState.value

        assertTrue(state.isBackupNoticeVisible)
        assertTrue(state.isBackupFolderUnavailable)
    }

    @Test
    fun `배너를 닫으면 다시 보이지 않도록 적는다`() {
        val viewModel = viewModel()

        viewModel.sendIntent(MainIntent.DismissBackupNotice)

        assertFalse(viewModel.uiState.value.isBackupNoticeVisible)
        coVerify { markBackup() }
    }
}
