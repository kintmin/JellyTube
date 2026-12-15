package com.kintmin.data.repository_impl

import com.kintmin.data.file_share.DeviceAudioTransferName
import com.kintmin.data.local_file.FileManager
import com.kintmin.domain.device_transfer.model.MigrationFile
import com.kintmin.domain.device_transfer.model.MigrationFileKind
import com.kintmin.domain.device_transfer.model.MigrationPlan
import com.kintmin.domain.device_transfer.model.MigrationStagingArea
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

/** 기기 곡은 보낸 쪽이 지은 이름 그대로 받는 쪽 앱 파일이 된다. */
class DataMigrationReceivedDeviceAudioTest {

    private val root = Files.createTempDirectory("migration").toFile().apply { deleteOnExit() }
    private val audioDir = File(root, "audio").apply { mkdirs() }
    private val fileManager = mockk<FileManager> {
        every { getAudioFileFullPath(any()) } answers { Result.success(File(audioDir, firstArg<String>()).path) }
        every { getMigrationStagingDirPath() } returns Result.success(File(root, "staging").path)
    }
    private val repository = DataMigrationRepositoryImpl(
        audioMediaFacade = mockk {
            coEvery { applyMigrationPlan(any()) } returns emptyMap()
            coEvery { existsDeviceAudio(any()) } returns false
        },
        fileManager = fileManager,
        migrationDataSource = mockk(),
    )

    @Test
    fun `받은 기기 곡은 보낸 쪽 URI 가 아니라 앱 음원 폴더에 둔다`() = runTest {
        val staged = File(root, "staging/TRANSFER/AUDIO/$NAME").apply { parentFile.mkdirs(); writeBytes(ByteArray(3)) }

        repository.applyPlan(MigrationStagingArea.TRANSFER, plan()).getOrThrow()

        assertTrue(File(audioDir, NAME).exists())
        assertTrue(!staged.exists())
    }

    @Test
    fun `앱에 있는 받은 기기 곡을 다시 보내면 그 앱 파일을 보낸다`() = runTest {
        val received = File(audioDir, NAME).apply { writeBytes(ByteArray(3)) }

        assertEquals(received.path, repository.resolveFilePath(MigrationFile(MigrationFileKind.AUDIO, NAME)).getOrThrow())
    }

    @Test
    fun `받은 기기 곡의 앱 파일이 없으면 보낸 기기의 주소로 이 기기의 곡을 열지 않는다`() = runTest {
        assertTrue(repository.resolveFilePath(MigrationFile(MigrationFileKind.AUDIO, NAME)).isFailure)
    }

    private fun plan() = MigrationPlan(
        newAudioMedias = emptyList(),
        newPlaylists = emptyList(),
        trackAdditions = emptyList(),
        uncategorizedRemovals = emptyList(),
        editProjects = emptyList(),
        steps = emptyList(),
        requiredFiles = setOf(MigrationFile(MigrationFileKind.AUDIO, NAME)),
        playlistRefBySourceId = emptyMap(),
    )

    private companion object {
        val NAME = DeviceAudioTransferName.build("abc", "content://media/external/audio/media/1") + ".mp3"
    }
}
