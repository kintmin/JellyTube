package com.kintmin.domain.backup

import com.kintmin.domain.backup.model.BackupFailureReason
import com.kintmin.domain.backup.model.BackupFolder
import com.kintmin.domain.backup.model.BackupOutcome
import com.kintmin.domain.backup.model.BackupStatus
import com.kintmin.domain.backup.repository.BackupRepository
import com.kintmin.domain.backup.usecase.BackupIfDueUseCase
import com.kintmin.domain.backup.usecase.BackupNowUseCase
import com.kintmin.domain.backup.usecase.RegisterBackupFolderUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import com.kintmin.log.AppLog
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import kotlin.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BackupIfDueUseCaseTest {

    private val folder = BackupFolder("content://tree/download", "Download/JellyTube")
    private val now = Instant.parse("2026-11-21T12:00:00Z").toEpochMilliseconds()
    private val yesterday = Instant.parse("2026-11-20T12:00:00Z").toEpochMilliseconds()
    private val earlierToday = Instant.parse("2026-11-21T01:00:00Z").toEpochMilliseconds()

    private val backupRepository = mockk<BackupRepository> {
        coEvery { registerFolder(any()) } returns Result.success(Unit)
    }
    private val backupNow = mockk<BackupNowUseCase> {
        coEvery { this@mockk(any()) } returns Result.success(BackupOutcome.WRITTEN)
    }
    private val appLog = mockk<AppLog>(relaxed = true)
    private val useCase = BackupIfDueUseCase(backupRepository, backupNow)

    private fun status(
        folder: BackupFolder? = this.folder,
        lastSuccess: Long? = null,
        lastFailure: Long? = null,
    ) = every { backupRepository.getStatusFlow() } returns flowOf(
        BackupStatus(folder, lastSuccess, lastFailure, lastFailure?.let { BackupFailureReason.FOLDER_UNAVAILABLE }),
    )

    private suspend fun run() = useCase(now, TimeZone.UTC).getOrThrow()

    @Test
    fun `처음 설치한 기기는 날짜가 바뀐 첫 기회에 쓴다`() = runTest {
        status()

        assertEquals(BackupOutcome.WRITTEN, run())
    }

    @Test
    fun `오늘 이미 썼거나 폴더가 없으면 쓰지 않는다`() = runTest {
        status(lastSuccess = earlierToday)
        assertNull(run())

        status(folder = null)
        assertNull(run())

        coVerify(exactly = 0) { backupNow(any()) }
    }

    @Test
    fun `폴더에 남은 백업이 있어도 쓴다 — 파일이 설치마다 갈라져 덮을 일이 없다`() = runTest {
        status()

        assertEquals(BackupOutcome.WRITTEN, run())
        coVerify(exactly = 0) { backupRepository.listFolderBackups() }
    }

    @Test
    fun `오늘 이미 실패했으면 앱이 내려갈 때마다 다시 만들지 않고 어제 실패면 다시 쓴다`() = runTest {
        status(lastSuccess = yesterday, lastFailure = earlierToday)
        assertNull(run())

        status(lastSuccess = null, lastFailure = yesterday)
        assertEquals(BackupOutcome.WRITTEN, run())
    }

    @Test
    fun `폴더를 고르면 그 안에 백업이 있어도 바로 쓴다 — 옛 백업은 목록에 남아 고를 수 있다`() = runTest {
        status()

        val outcome = RegisterBackupFolderUseCase(backupRepository, backupNow, appLog)(folder, now).getOrThrow()

        assertEquals(BackupOutcome.WRITTEN, outcome)
        coVerify(exactly = 0) { backupRepository.listFolderBackups() }
    }
}
