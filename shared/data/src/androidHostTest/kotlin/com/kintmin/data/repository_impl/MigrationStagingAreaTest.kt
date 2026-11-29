package com.kintmin.data.repository_impl

import com.kintmin.domain.data_migration.model.MigrationFile
import com.kintmin.domain.data_migration.model.MigrationFileKind
import com.kintmin.domain.data_migration.model.MigrationStagingArea
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.Path.Companion.toPath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class MigrationStagingAreaTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val fileSystem = FileSystem.SYSTEM
    private val audio = MigrationFile(MigrationFileKind.AUDIO, "a.m4a")

    private fun repository() = DataMigrationRepositoryImpl(
        audioMediaFacade = mockk(),
        fileManager = mockk { every { getMigrationStagingDirPath() } returns Result.success(tempFolder.root.absolutePath) },
        migrationDataSource = mockk(),
    )

    @Test
    fun `기기 간 받기를 비워도 멈춘 복원이 받아 둔 파일은 남는다`() = runTest {
        val repository = repository()
        repository.stageText(MigrationStagingArea.RESTORE, audio, "restore").getOrThrow()
        repository.stageText(MigrationStagingArea.TRANSFER, audio, "transfer").getOrThrow()

        repository.clearStaging(MigrationStagingArea.TRANSFER).getOrThrow()

        assertEquals(setOf(audio), repository.fetchStagedFiles(MigrationStagingArea.RESTORE).getOrThrow())
        assertEquals(emptySet<MigrationFile>(), repository.fetchStagedFiles(MigrationStagingArea.TRANSFER).getOrThrow())
    }

    @Test
    fun `나누기 전 자리에 남은 파일은 기기 간 받기를 비울 때 함께 지운다`() = runTest {
        val legacy = tempFolder.root.absolutePath.toPath() / MigrationFileKind.AUDIO.name / "old.m4a"
        fileSystem.createDirectories(legacy.parent!!)
        fileSystem.write(legacy) { writeUtf8("old") }

        repository().clearStaging(MigrationStagingArea.TRANSFER).getOrThrow()

        assertFalse(fileSystem.exists(legacy))
    }
}
