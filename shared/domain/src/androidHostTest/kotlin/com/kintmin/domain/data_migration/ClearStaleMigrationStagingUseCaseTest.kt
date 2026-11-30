package com.kintmin.domain.data_migration

import com.kintmin.domain.data_migration.model.MigrationStagingArea
import com.kintmin.domain.data_migration.repository.DataMigrationRepository
import com.kintmin.domain.data_migration.usecase.ClearStaleMigrationStagingUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test

class ClearStaleMigrationStagingUseCaseTest {

    private val repository = mockk<DataMigrationRepository>()
    private val useCase = ClearStaleMigrationStagingUseCase(repository)

    @Test
    fun `복원이 받아 둔 곡을 7일 동안 손대지 않으면 비운다`() = runTest {
        coEvery { repository.clearStaleStaging(any(), any()) } returns Result.success(Unit)
        val now = 1_700_000_000_000L

        assertTrue(useCase(now).isSuccess)

        coVerify {
            repository.clearStaleStaging(MigrationStagingArea.RESTORE, now - 7L * 24 * 60 * 60 * 1000)
        }
    }
}
