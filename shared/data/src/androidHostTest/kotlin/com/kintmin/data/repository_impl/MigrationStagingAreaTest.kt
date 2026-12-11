package com.kintmin.data.repository_impl

import com.kintmin.domain.data_migration.model.MigrationFile
import com.kintmin.domain.data_migration.model.MigrationFileKind
import com.kintmin.domain.data_migration.model.MigrationStagingArea
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class MigrationStagingAreaTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val audio = MigrationFile(MigrationFileKind.AUDIO, "a.m4a")

    /** 파일 시스템의 수정 시간이 초 단위로 끊길 수 있어 경계에 붙이지 않고 하루씩 벌린다. */
    private val cutoff = 1_700_000_000_000L
    private val touched = cutoff + DAY
    private val untouched = cutoff - DAY

    private fun repository() = DataMigrationRepositoryImpl(
        audioMediaFacade = mockk(),
        audioMediaDao = mockk(),
        fileManager = mockk { every { getMigrationStagingDirPath() } returns Result.success(tempFolder.root.absolutePath) },
        migrationDataSource = mockk(),
    )

    private fun stagedFile(area: MigrationStagingArea, file: MigrationFile) =
        File(tempFolder.root, "${area.name}/${file.kind.name}/${file.name}")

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
    fun `손대지 않은 지 오래된 영역을 비운다`() = runTest {
        val repository = repository()
        repository.stageText(MigrationStagingArea.RESTORE, audio, "restore").getOrThrow()
        assertTrue(stagedFile(MigrationStagingArea.RESTORE, audio).setLastModified(untouched))

        repository.clearStaleStaging(MigrationStagingArea.RESTORE, cutoff).getOrThrow()

        assertEquals(emptySet<MigrationFile>(), repository.fetchStagedFiles(MigrationStagingArea.RESTORE).getOrThrow())
    }

    /** 기기 간 받기는 전송이 도는지 알 길이 없어 나이로 비우면 받던 것을 지운다 — 화면이 나갈 때 비우는 주인이 따로 있다. */
    @Test
    fun `건네지 않은 영역은 오래됐어도 비우지 않는다`() = runTest {
        val repository = repository()
        repository.stageText(MigrationStagingArea.TRANSFER, audio, "transfer").getOrThrow()
        assertTrue(stagedFile(MigrationStagingArea.TRANSFER, audio).setLastModified(untouched))

        repository.clearStaleStaging(MigrationStagingArea.RESTORE, cutoff).getOrThrow()

        assertEquals(setOf(audio), repository.fetchStagedFiles(MigrationStagingArea.TRANSFER).getOrThrow())
    }

    @Test
    fun `이어 받아 새 파일이 생긴 영역은 먼저 받아 둔 파일까지 남긴다`() = runTest {
        val repository = repository()
        val resumed = MigrationFile(MigrationFileKind.AUDIO, "b.m4a")
        repository.stageText(MigrationStagingArea.RESTORE, audio, "old").getOrThrow()
        repository.stageText(MigrationStagingArea.RESTORE, resumed, "resumed").getOrThrow()
        assertTrue(stagedFile(MigrationStagingArea.RESTORE, audio).setLastModified(untouched))
        assertTrue(stagedFile(MigrationStagingArea.RESTORE, resumed).setLastModified(touched))

        repository.clearStaleStaging(MigrationStagingArea.RESTORE, cutoff).getOrThrow()

        assertEquals(setOf(audio, resumed), repository.fetchStagedFiles(MigrationStagingArea.RESTORE).getOrThrow())
    }

    @Test
    fun `나누기 전 자리는 나이를 보지 않고 비운다`() = runTest {
        val legacy = File(tempFolder.root, "${MigrationFileKind.AUDIO.name}/old.m4a")
        legacy.parentFile!!.mkdirs()
        legacy.writeText("old")
        assertTrue(legacy.setLastModified(touched))

        repository().clearStaleStaging(MigrationStagingArea.RESTORE, cutoff).getOrThrow()

        assertFalse(legacy.exists())
    }

    private companion object {
        const val DAY = 24L * 60 * 60 * 1000
    }
}
