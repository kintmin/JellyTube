package com.kintmin.data.repository_impl

import com.kintmin.data.local_db.dao_facade.AudioMediaFacade
import com.kintmin.data.local_file.FileManager
import com.kintmin.domain.device_transfer.model.MigrationAudioFile
import com.kintmin.domain.device_transfer.model.MigrationStagingArea
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

/** 백업이 가리키던 기기 파일을 이 기기에서 다시 찾는다. 다른 파일에 이으면 다른 곡을 조용히 튼다. */
class DataMigrationMatchDeviceAudioTest {

    private val root = Files.createTempDirectory("migration").toFile().apply { deleteOnExit() }
    private val imageDir = File(root, "image").apply { mkdirs() }
    private val deviceAudio = MigrationAudioFile.Device("content://media/external/audio/media/1", "abc")
    private val facade = mockk<AudioMediaFacade> { coEvery { existsDeviceAudio(any()) } returns false }
    private val fileManager = mockk<FileManager> {
        every { getImageFileFullPath(any()) } answers { Result.success(File(imageDir, firstArg<String>()).path) }
        every { getMigrationStagingDirPath() } returns Result.success(File(root, "staging").path)
        coEvery { canReadDeviceAudio(any()) } returns true
    }
    private val repository = DataMigrationRepositoryImpl(facade, fileManager, migrationDataSource = mockk())

    private fun readsAs(sha256: String) {
        coEvery { fileManager.computeSha256(deviceAudio.uri) } returns Result.success(sha256)
        coEvery { fileManager.extractDeviceAudioImage(deviceAudio.uri) } answers {
            File(imageDir, ART).writeBytes(ByteArray(3))
            Result.success(ART)
        }
    }

    @Test
    fun `같은 파일이면 꺼낸 그림을 임시 공간으로 옮겨 함께 반영되게 한다`() = runTest {
        readsAs("abc")

        val match = repository.matchDeviceAudio(MigrationStagingArea.RESTORE, deviceAudio).getOrThrow()

        assertEquals(ART, match?.imageFileName)
        assertTrue(File(root, "staging/RESTORE/IMAGE/$ART").exists())
        assertFalse(File(imageDir, ART).exists())
    }

    @Test
    fun `내용이 다른 파일이면 잇지 않고 꺼낸 그림도 남기지 않는다`() = runTest {
        readsAs("other")

        assertNull(repository.matchDeviceAudio(MigrationStagingArea.RESTORE, deviceAudio).getOrThrow())
        assertFalse(File(imageDir, ART).exists())
    }

    @Test
    fun `꺼낸 그림을 옮기지 못하면 그림을 지우고 실패한다`() = runTest {
        readsAs("abc")
        every { fileManager.getMigrationStagingDirPath() } returns Result.failure(IllegalStateException())

        assertTrue(repository.matchDeviceAudio(MigrationStagingArea.RESTORE, deviceAudio).isFailure)
        assertFalse(File(imageDir, ART).exists())
    }

    @Test
    fun `읽을 수 없으면 실패가 아니라 찾지 못한 것이다`() = runTest {
        coEvery { fileManager.canReadDeviceAudio(any()) } returns false

        assertNull(repository.matchDeviceAudio(MigrationStagingArea.RESTORE, deviceAudio).getOrThrow())
    }

    @Test
    fun `이 기기의 다른 곡이 이미 그 URI 를 가리키면 잇지 않는다`() = runTest {
        readsAs("abc")
        coEvery { facade.existsDeviceAudio(deviceAudio.uri) } returns true

        assertNull(repository.matchDeviceAudio(MigrationStagingArea.RESTORE, deviceAudio).getOrThrow())
    }

    private companion object {
        const val ART = "art.jpg"
    }
}
