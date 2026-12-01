package com.kintmin.domain.backup

import com.kintmin.domain.app_setting.repository.AppSettingRepository
import com.kintmin.domain.backup.model.BackupFailureReason
import com.kintmin.domain.backup.model.BackupFolder
import com.kintmin.domain.backup.model.BackupStatus
import com.kintmin.domain.backup.repository.BackupRepository
import com.kintmin.domain.backup.usecase.RecordBackupFailureUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class RecordBackupFailureUseCaseTest {

    private val folder = BackupFolder("content://tree/1", "Download")
    private val backupRepository = mockk<BackupRepository> {
        coEvery { recordFailure(any(), any()) } returns Result.success(Unit)
    }
    private val appSettingRepository = mockk<AppSettingRepository> {
        coEvery { resetBackupNoticeShown() } returns Result.success(Unit)
    }
    private val useCase = RecordBackupFailureUseCase(backupRepository, appSettingRepository)

    private fun givenStatus(status: BackupStatus) {
        every { backupRepository.getStatusFlow() } returns flowOf(status)
    }

    @Test
    fun `폴더에 접근할 수 없게 되면 닫힌 첫 화면 안내를 되살린다`() = runTest {
        givenStatus(BackupStatus(folder, 1_000, null, null))

        useCase(2_000, BackupFailureReason.FOLDER_UNAVAILABLE)

        coVerify { appSettingRepository.resetBackupNoticeShown() }
        coVerify { backupRepository.recordFailure(2_000, BackupFailureReason.FOLDER_UNAVAILABLE) }
    }

    @Test
    fun `이미 접근할 수 없던 상태면 닫은 안내를 다시 띄우지 않는다`() = runTest {
        givenStatus(BackupStatus(folder, 1_000, 2_000, BackupFailureReason.FOLDER_UNAVAILABLE))

        useCase(3_000, BackupFailureReason.FOLDER_UNAVAILABLE)

        coVerify(exactly = 0) { appSettingRepository.resetBackupNoticeShown() }
        coVerify { backupRepository.recordFailure(3_000, BackupFailureReason.FOLDER_UNAVAILABLE) }
    }

    @Test
    fun `쓰기 실패는 안내를 되살리지 않는다`() = runTest {
        givenStatus(BackupStatus(folder, 1_000, null, null))

        useCase(2_000, BackupFailureReason.WRITE_FAILED)

        coVerify(exactly = 0) { appSettingRepository.resetBackupNoticeShown() }
    }

    @Test
    fun `상태를 읽지 못하면 던지지 않고 실패로 돌려준다`() = runTest {
        every { backupRepository.getStatusFlow() } returns flow { throw IOException("읽기 실패") }

        assertTrue(useCase(2_000, BackupFailureReason.FOLDER_UNAVAILABLE).isFailure)
    }
}
