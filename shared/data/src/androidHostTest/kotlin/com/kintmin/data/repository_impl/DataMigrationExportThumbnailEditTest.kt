package com.kintmin.data.repository_impl

import com.kintmin.data.local_file.FileManager
import com.kintmin.domain.device_transfer.model.MigrationAudioFile
import com.kintmin.domain.device_transfer.model.MigrationAudioMedia
import com.kintmin.domain.device_transfer.model.MigrationFile
import com.kintmin.domain.device_transfer.model.MigrationFileKind
import com.kintmin.domain.device_transfer.model.MigrationScope
import com.kintmin.domain.device_transfer.model.MigrationSnapshot
import com.kintmin.domain.device_transfer.model.MigrationThumbnailEdit
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import java.io.File
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test

class DataMigrationExportThumbnailEditTest {

    @Test
    fun `썸네일 편집에 쓴 그림도 보낼 파일 목록에 싣는다`() = runTest {
        val image = File.createTempFile("edit", ".webp").apply { writeBytes(ByteArray(10)); deleteOnExit() }
        val fileManager = mockk<FileManager> {
            every { getImageFileFullPath(IMAGE) } returns Result.success(image.absolutePath)
            every { getAudioFileFullPath(any()) } returns Result.failure(Exception())
        }
        val snapshot = MigrationSnapshot(listOf(audio()), emptyList(), emptyList(), emptyList(), emptyList())
            .copy(audioMediaThumbnailEdits = listOf(MigrationThumbnailEdit(targetId = 1, documentJson = "{}", imageFileNames = listOf(IMAGE))))
        val repository = DataMigrationRepositoryImpl(
            audioMediaFacade = mockk { coEvery { fetchMigrationSnapshot() } returns snapshot },
            fileManager = fileManager,
            migrationDataSource = mockk(),
        )

        val export = repository.exportData(MigrationScope.Everything(includesSecret = true)).getOrThrow()

        assertTrue(export.files.any { it.file == MigrationFile(MigrationFileKind.IMAGE, IMAGE) })
    }

    private fun audio() = MigrationAudioMedia(
        id = 1,
        source = "fileShare://sha256/abc",
        name = "곡",
        artist = "",
        description = "",
        rawAudioDurationSeconds = null,
        audioFile = MigrationAudioFile.App("a.m4a"),
        imageFileName = null,
        lyricFileName = null,
        tjKaraokeNumber = null,
        editedAudioFileName = null,
        editedAudioDurationSeconds = null,
        createdTimeMillis = 0L,
    )

    private companion object {
        const val IMAGE = "original.webp"
    }
}
