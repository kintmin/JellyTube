package com.kintmin.data.repository_impl

import com.kintmin.data.file_share.DeviceAudioTransferName
import com.kintmin.data.local_file.FileManager
import com.kintmin.domain.device_transfer.model.MigrationAudioFile
import com.kintmin.domain.device_transfer.model.MigrationAudioMedia
import com.kintmin.domain.device_transfer.model.MigrationFile
import com.kintmin.domain.device_transfer.model.MigrationFileEntry
import com.kintmin.domain.device_transfer.model.MigrationFileKind
import com.kintmin.domain.device_transfer.model.MigrationMelodyProject
import com.kintmin.domain.device_transfer.model.MigrationScope
import com.kintmin.domain.device_transfer.model.MigrationSnapshot
import com.kintmin.domain.melody_studio.model.MelodyAudioLayer
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.model.MelodyScore
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DataMigrationExportDeviceAudioTest {

    private val fileManager = mockk<FileManager> {
        every { getAudioFileFullPath(any()) } answers { Result.success("/app/audio/${firstArg<String>()}") }
        every { getMelodyMaterialFullPath(any()) } answers { Result.success("/app/melody/${firstArg<String>()}") }
    }

    private fun repository(vararg audios: MigrationAudioMedia, melodyProjects: List<MigrationMelodyProject> = emptyList()) = DataMigrationRepositoryImpl(
        audioMediaFacade = mockk {
            coEvery { fetchMigrationSnapshot() } returns
                MigrationSnapshot(audios.toList(), emptyList(), emptyList(), emptyList(), emptyList(), melodyProjects = melodyProjects)
            coEvery { existsMelodyDeviceAudio(any()) } answers {
                melodyProjects.any { project -> project.score.materials.any { (it as? MelodyMaterial.DeviceAudio)?.uri == firstArg<String>() } }
            }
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

    @Test
    fun `프로젝트에 얹은 기기 음원은 파일을 실어 보내 받는 쪽이 복사한 음원으로 갖고, 읽지 못한 것은 알 수 있게 그대로 보낸다`() = runTest {
        val gone = "content://media/external/audio/media/2"
        coEvery { fileManager.computeSha256(URI) } returns Result.success("abc")
        coEvery { fileManager.computeSha256(gone) } returns Result.failure(Exception())
        coEvery { fileManager.getAudioFileExt(URI) } returns Result.success("mp3")
        coEvery { fileManager.getFileSizeBytes(URI) } returns Result.success(1234L)

        val repository = repository(melodyProjects = listOf(melodyProject(URI, gone)))
        val export = repository.exportData(MigrationScope.Everything(includesSecret = true)).getOrThrow()

        val file = MigrationFile(MigrationFileKind.MELODY_MATERIAL, "$DEVICE_NAME.mp3")
        assertEquals(
            setOf(MelodyMaterial.CopiedAudio(file.name, "녹음"), MelodyMaterial.DeviceAudio(gone, "녹음")),
            export.snapshot.melodyProjects.single().score.materials,
        )
        assertEquals(listOf(MigrationFileEntry(file, 1234L)), export.files)
        assertEquals(URI, repository.resolveFilePath(file).getOrThrow())
    }

    @Test
    fun `이전으로 받은 프로젝트 음원의 파일이 없으면 이름에 담긴 남의 기기 주소를 열지 않는다`() = runTest {
        val file = MigrationFile(MigrationFileKind.MELODY_MATERIAL, "$DEVICE_NAME.mp3")

        assertTrue(repository().resolveFilePath(file).isFailure)
    }

    @Test
    fun `폴더를 벗어나는 이름이 저장돼 있어도 앱의 다른 파일을 내주지 않는다`() = runTest {
        val names = listOf("../databases/jelly_tube_database", "/data/data/app/databases/jelly_tube_database")
        val project = melodyProject().copy(
            score = MelodyScore(layers = names.map { MelodyAudioLayer.initial(MelodyMaterial.CopiedAudio(it, "녹음"), 1_000) }),
        )
        val repository = repository(melodyProjects = listOf(project))

        assertEquals(emptyList<MigrationFileEntry>(), repository.exportData(MigrationScope.Everything(includesSecret = true)).getOrThrow().files)
        names.forEach { assertTrue(repository.resolveFilePath(MigrationFile(MigrationFileKind.MELODY_MATERIAL, it)).isFailure) }
    }

    private fun melodyProject(vararg uris: String) = MigrationMelodyProject(
        name = "새 멜로디",
        score = MelodyScore(layers = uris.map { MelodyAudioLayer.initial(MelodyMaterial.DeviceAudio(it, "녹음"), 1_000) }),
        createdTimeMillis = 1, changedTimeMillis = 1, savedTimeMillis = null, audioMediaId = null,
    )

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
