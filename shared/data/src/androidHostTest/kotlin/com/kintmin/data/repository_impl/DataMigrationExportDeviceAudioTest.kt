package com.kintmin.data.repository_impl

import com.kintmin.data.file_share.DeviceAudioTransferName
import com.kintmin.data.local_file.FileManager
import com.kintmin.domain.device_transfer.model.MigrationAudioFile
import com.kintmin.domain.device_transfer.model.MigrationAudioMedia
import com.kintmin.domain.device_transfer.model.MigrationFile
import com.kintmin.domain.device_transfer.model.MigrationFileEntry
import com.kintmin.domain.device_transfer.model.MigrationFileKind
import com.kintmin.domain.device_transfer.model.MigrationScope
import com.kintmin.domain.device_transfer.model.MigrationSnapshot
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class DataMigrationExportDeviceAudioTest {

    private val fileManager = mockk<FileManager> {
        every { getAudioFileFullPath(any()) } answers { Result.success("/app/audio/${firstArg<String>()}") }
    }

    private fun repository(vararg audios: MigrationAudioMedia) = DataMigrationRepositoryImpl(
        audioMediaFacade = mockk {
            coEvery { fetchMigrationSnapshot() } returns
                MigrationSnapshot(audios.toList(), emptyList(), emptyList(), emptyList(), emptyList())
            coEvery { existsDeviceAudio(URI) } returns true
        },
        fileManager = fileManager,
        migrationDataSource = mockk(),
    )

    @Test
    fun `기기 곡은 원본의 확장자를 붙인 이름과 원본 크기로 싣고 그 이름이 원본 주소로 풀린다`() = runTest {
        coEvery { fileManager.getAudioFileExt(URI) } returns Result.success("mp3")
        coEvery { fileManager.getFileSizeBytes(URI) } returns Result.success(1234L)

        val repository = repository(audio(MigrationAudioFile.Device(URI, "abc")))
        val export = repository.exportData(MigrationScope.Everything(includesSecret = true)).getOrThrow()

        val sentName = "$DEVICE_NAME.mp3"
        assertEquals(listOf(MigrationAudioFile.App(sentName)), export.snapshot.audioMedias.map { it.audioFile })
        assertEquals(listOf(MigrationFileEntry(MigrationFile(MigrationFileKind.AUDIO, sentName), 1234L)), export.files)
        assertEquals(URI, repository.resolveFilePath(MigrationFile(MigrationFileKind.AUDIO, sentName)).getOrThrow())
    }

    @Test
    fun `읽지 못하는 기기 원본은 파일 목록에서 빠진다`() = runTest {
        coEvery { fileManager.getAudioFileExt(URI) } returns Result.failure(Exception())
        coEvery { fileManager.getFileSizeBytes(URI) } returns Result.failure(Exception())

        val export = repository(audio(MigrationAudioFile.Device(URI, "abc"))).exportData(MigrationScope.Everything(includesSecret = true)).getOrThrow()

        assertEquals(emptyList<MigrationFileEntry>(), export.files)
    }

    private fun audio(file: MigrationAudioFile) = MigrationAudioMedia(
        id = 1,
        source = "fileShare://sha256/abc",
        name = "곡",
        artist = "",
        description = "",
        rawAudioDurationSeconds = null,
        audioFile = file,
        imageFileName = null,
        lyricFileName = null,
        tjKaraokeNumber = null,
        editedAudioFileName = null,
        editedAudioDurationSeconds = null,
        createdTimeMillis = 0L,
    )

    private companion object {
        const val URI = "content://media/external/audio/media/1"
        val DEVICE_NAME = DeviceAudioTransferName.build("abc", URI)
    }
}
