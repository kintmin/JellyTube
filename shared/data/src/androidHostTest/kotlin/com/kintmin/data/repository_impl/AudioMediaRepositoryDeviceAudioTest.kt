package com.kintmin.data.repository_impl

import com.kintmin.data.local_db.dao.AudioMediaDao
import com.kintmin.data.local_db.dao_facade.AddNewAudioMediaResult
import com.kintmin.data.local_db.dao_facade.AudioMediaFacade
import com.kintmin.data.local_db.model.AudioMediaEntity
import com.kintmin.data.local_db.model.PlaylistEntity
import com.kintmin.data.local_file.FileManager
import com.kintmin.data.local_file.model.CopiedAudioDto
import com.kintmin.data.local_file.model.DeviceAudioMetadataDto
import com.kintmin.domain.audio_media.model.AlreadyDownloadedMedia
import com.kintmin.domain.audio_media.model.AudioFile
import com.kintmin.domain.audio_media.model.DeviceAudioRegistration
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioMediaRepositoryDeviceAudioTest {

    private val dao = mockk<AudioMediaDao>(relaxed = true) {
        coEvery { existsByDeviceAudioUri(any()) } returns false
        coEvery { findBySource(any()) } returns null
        coEvery { findByDeviceAudioSha256(any()) } returns null
    }
    private val addedEntity = slot<AudioMediaEntity>()
    private val facade = mockk<AudioMediaFacade> {
        coEvery { addNewAudioMedia(capture(addedEntity), any(), any()) } returns
            AddNewAudioMediaResult(audioMediaId = 1, totalPlaylist = totalPlaylist, totalPlaylistId = 1, resolvedPlaylistId = 1)
    }
    private val fileManager = mockk<FileManager>(relaxed = true) {
        coEvery { readDeviceAudio(NEW_URI) } returns Result.success(DeviceAudioMetadataDto(SHA, "곡", "가수", 1000, "cover.webp"))
        every { getImageFileFullPath(any()) } answers { Result.success("/image/${firstArg<String>()}") }
        coEvery { deleteFileAtFullPath(any()) } returns Result.success(Unit)
    }
    private val repository = AudioMediaRepositoryImpl(facade, dao, mockk(), fileManager, mockk(), mockk())

    private suspend fun register() = repository.registerDeviceAudio(NEW_URI, null, false).getOrThrow()

    @Test
    fun `이미 가리키는 파일이면 건너뛴다`() = runTest {
        coEvery { dao.existsByDeviceAudioUri(NEW_URI) } returns true

        assertEquals(DeviceAudioRegistration.AlreadyExists, register())
    }

    @Test
    fun `새 파일은 앱 파일 없이 원본을 가리키는 곡으로 들인다`() = runTest {
        assertTrue(register() is DeviceAudioRegistration.Added)

        assertEquals(NEW_URI, addedEntity.captured.deviceAudioUri)
        assertNull(addedEntity.captured.audioFileNameWithExt)
        assertEquals("fileShare://sha256/$SHA", addedEntity.captured.source)
        assertEquals(SHA, addedEntity.captured.deviceAudioSha256)
    }

    @Test
    fun `같은 내용의 곡이 원본을 잃었으면 이 파일로 다시 잇는다`() = runTest {
        coEvery { dao.findByDeviceAudioSha256(SHA) } returns deviceEntity(OLD_URI)
        coEvery { fileManager.canReadDeviceAudio(OLD_URI) } returns false
        coEvery { dao.getDataById(7) } returns deviceEntity(NEW_URI)

        val relinked = register() as DeviceAudioRegistration.Relinked
        assertEquals(AudioFile.Device(NEW_URI), relinked.relinked.audioFile)
        coVerify { dao.relinkDeviceAudio(7, NEW_URI) }
        coVerify { fileManager.deleteFileAtFullPath("/image/cover.webp") }
    }

    @Test
    fun `기기로 옮긴 곡은 출처가 받은 주소여도 내용으로 다시 잇는다`() = runTest {
        coEvery { dao.findByDeviceAudioSha256(SHA) } returns deviceEntity(OLD_URI).copy(source = "https://youtu.be/x")
        coEvery { fileManager.canReadDeviceAudio(OLD_URI) } returns false
        coEvery { dao.getDataById(7) } returns deviceEntity(NEW_URI)

        assertTrue(register() is DeviceAudioRegistration.Relinked)
        coVerify { dao.relinkDeviceAudio(7, NEW_URI) }
    }

    @Test
    fun `같은 내용의 곡이 원본을 읽을 수 있으면 건너뛴다`() = runTest {
        coEvery { dao.findByDeviceAudioSha256(SHA) } returns deviceEntity(OLD_URI)
        coEvery { fileManager.canReadDeviceAudio(OLD_URI) } returns true

        assertEquals(DeviceAudioRegistration.AlreadyExists, register())
        coVerify(exactly = 0) { dao.relinkDeviceAudio(any(), any()) }
    }

    @Test
    fun `같은 내용의 곡이 앱 파일을 가지면 건너뛴다`() = runTest {
        coEvery { dao.findBySource(any()) } returns deviceEntity(null).copy(audioFileNameWithExt = "a.m4a")

        assertEquals(DeviceAudioRegistration.AlreadyExists, register())
        coVerify(exactly = 0) { dao.relinkDeviceAudio(any(), any()) }
    }

    @Test
    fun `공유로 받은 파일은 기기 원본이어도 복사로 들인다`() = runTest {
        coEvery { dao.getDataBySource(any()) } throws IllegalStateException()

        repository.importSharedAudio(PICKED_URI, null, false)

        coVerify { fileManager.copyAudioFromContentUri(PICKED_URI) }
    }

    @Test
    fun `기기로 옮기면 곡이 새 파일을 가리킨 뒤에 앱 파일을 지운다`() = runTest {
        coEvery { dao.getDataById(7) } returns deviceEntity(null).copy(audioFileNameWithExt = "a.m4a")
        every { fileManager.getAudioFileFullPath("a.m4a") } returns Result.success("/audio/a.m4a")
        coEvery { fileManager.exportAudioToMusicFolder("/audio/a.m4a", any(), any()) } returns Result.success(NEW_URI)
        coEvery { fileManager.computeSha256(any()) } returns Result.success(SHA)
        coEvery { dao.moveAudioToDevice(7, "a.m4a", NEW_URI, SHA) } returns 1

        repository.moveAudioToDevice(7).getOrThrow()

        coVerifyOrder {
            dao.moveAudioToDevice(7, "a.m4a", NEW_URI, SHA)
            fileManager.deleteFileAtFullPath("/audio/a.m4a")
        }
    }

    @Test
    fun `곡을 바꾸지 못하면 앱 파일을 남긴다`() = runTest {
        coEvery { dao.getDataById(7) } returns deviceEntity(null).copy(audioFileNameWithExt = "a.m4a")
        every { fileManager.getAudioFileFullPath("a.m4a") } returns Result.success("/audio/a.m4a")
        coEvery { fileManager.exportAudioToMusicFolder(any(), any(), any()) } returns Result.success(NEW_URI)
        coEvery { fileManager.computeSha256(any()) } returns Result.success(SHA)
        coEvery { dao.moveAudioToDevice(any(), any(), any(), any()) } returns 0

        assertTrue(repository.moveAudioToDevice(7).isFailure)
        coVerify(exactly = 0) { fileManager.deleteFileAtFullPath("/audio/a.m4a") }
    }

    @Test
    fun `음악 폴더의 같은 파일을 이미 다른 곡이 가리키면 옮기지 않는다`() = runTest {
        coEvery { dao.getDataById(7) } returns deviceEntity(null).copy(audioFileNameWithExt = "a.m4a")
        every { fileManager.getAudioFileFullPath("a.m4a") } returns Result.success("/audio/a.m4a")
        coEvery { fileManager.computeSha256(any()) } returns Result.success(SHA)
        coEvery { fileManager.exportAudioToMusicFolder(any(), any(), any()) } returns Result.success(NEW_URI)
        coEvery { dao.existsByDeviceAudioUri(NEW_URI) } returns true

        assertTrue(repository.moveAudioToDevice(7).isFailure)
        coVerify(exactly = 0) { dao.moveAudioToDevice(any(), any(), any(), any()) }
        coVerify(exactly = 0) { fileManager.deleteFileAtFullPath("/audio/a.m4a") }
    }

    @Test
    fun `음악 폴더의 같은 이름 파일이 내용이 다르면 옮기지 않고 앱 파일을 남긴다`() = runTest {
        coEvery { dao.getDataById(7) } returns deviceEntity(null).copy(audioFileNameWithExt = "a.m4a")
        every { fileManager.getAudioFileFullPath("a.m4a") } returns Result.success("/audio/a.m4a")
        coEvery { fileManager.computeSha256("/audio/a.m4a") } returns Result.success(SHA)
        coEvery { fileManager.exportAudioToMusicFolder(any(), any(), any()) } returns Result.success(NEW_URI)
        coEvery { fileManager.computeSha256(NEW_URI) } returns Result.success("other")

        assertTrue(repository.moveAudioToDevice(7).isFailure)
        coVerify(exactly = 0) { dao.moveAudioToDevice(any(), any(), any(), any()) }
        coVerify(exactly = 0) { fileManager.deleteFileAtFullPath("/audio/a.m4a") }
    }

    @Test
    fun `기기로 옮긴 곡과 내용이 같은 파일을 공유로 받으면 이미 있는 곡이다`() = runTest {
        coEvery { fileManager.copyAudioFromContentUri(PICKED_URI) } returns
            Result.success(CopiedAudioDto("copy.m4a", SHA, "곡", null, null, null))
        every { fileManager.getAudioFileFullPath("copy.m4a") } returns Result.success("/audio/copy.m4a")
        coEvery { dao.getDataBySource(any()) } throws IllegalStateException()
        coEvery { dao.findByDeviceAudioSha256(SHA) } returns deviceEntity(OLD_URI).copy(source = "https://youtu.be/x")

        assertTrue(repository.importSharedAudio(PICKED_URI, null, false).exceptionOrNull() is AlreadyDownloadedMedia)
        coVerify(exactly = 0) { facade.addNewAudioMedia(any(), any(), any()) }
        coVerify { fileManager.deleteFileAtFullPath("/audio/copy.m4a") }
    }

    private fun deviceEntity(uri: String?) = AudioMediaEntity(
        id = 7,
        source = "fileShare://sha256/$SHA",
        name = "곡",
        artist = "",
        description = "",
        audioFileNameWithExt = null,
        deviceAudioUri = uri,
    )
}

private const val SHA = "abc"
private const val PICKED_URI = "content://com.android.providers.media.documents/document/audio%3A9"
private const val NEW_URI = "content://media/external/audio/media/9"
private const val OLD_URI = "content://media/external/audio/media/3"
private val totalPlaylist = PlaylistEntity(name = "전체", description = "", audioMediaCount = 1, rawPlayTimeDuration = 0, isCustomImage = false)
