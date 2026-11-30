package com.kintmin.domain.backup

import com.kintmin.domain.backup.model.BackupFailureReason
import com.kintmin.domain.backup.model.BackupFileInvalidException
import com.kintmin.domain.backup.model.BackupFolderUnavailableException
import com.kintmin.domain.backup.repository.BackupRepository
import com.kintmin.domain.backup.usecase.FetchFolderBackupsUseCase
import com.kintmin.domain.backup.usecase.RecordBackupFailureUseCase
import com.kintmin.log.AppLog
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test

class FetchFolderBackupsUseCaseTest {

    private val backupRepository = mockk<BackupRepository>()
    private val recordFailure = mockk<RecordBackupFailureUseCase> {
        coEvery { this@mockk(any(), any()) } returns Result.success(Unit)
    }
    private val useCase = FetchFolderBackupsUseCase(backupRepository, recordFailure, mockk<AppLog>(relaxed = true))

    @Test
    fun `폴더에 접근할 수 없어 읽지 못하면 백업 실패로 적는다`() = runTest {
        coEvery { backupRepository.listFolderBackups() } returns Result.failure(BackupFolderUnavailableException())

        useCase(1_000)

        coVerify { recordFailure(1_000, BackupFailureReason.FOLDER_UNAVAILABLE) }
    }

    @Test
    fun `폴더 접근이 아닌 이유로 읽지 못하면 백업 실패로 적지 않는다`() = runTest {
        coEvery { backupRepository.listFolderBackups() } returns Result.failure(BackupFileInvalidException())

        useCase(1_000)

        coVerify(exactly = 0) { recordFailure(any(), any()) }
    }
}
