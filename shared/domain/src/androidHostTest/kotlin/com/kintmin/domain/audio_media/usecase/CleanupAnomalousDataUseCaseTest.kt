package com.kintmin.domain.audio_media.usecase

import com.kintmin.domain.audio_edit.repository.AudioEditRepository
import com.kintmin.domain.audio_media.model.AudioFile
import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.melody_studio.repository.MelodyProjectRepository
import com.kintmin.domain.playlist.repository.PlaylistRepository
import com.kintmin.domain.thumbnail_edit.repository.ThumbnailEditRepository
import com.kintmin.log.AppLog
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class CleanupAnomalousDataUseCaseTest {

    private val audioMediaRepository = mockk<AudioMediaRepository> {
        coEvery { deleteOrphanAudioMedia() } returns Result.success(emptyList())
        coEvery { listAudioAndImageFileFullPaths() } returns Result.success(emptyList())
        coEvery { deleteFileAtFullPath(any()) } returns Result.success(Unit)
        coEvery { getAudioMediaListIncludingSecret() } returns Result.success(emptyList())
    }
    private val playlistRepository = mockk<PlaylistRepository> {
        every { getGeneralPlaylistFlow() } returns flowOf(emptyList())
        every { getSecretPlaylistFlow() } returns flowOf(emptyList())
    }
    private val audioEditRepository = mockk<AudioEditRepository>()
    private val thumbnailEditRepository = mockk<ThumbnailEditRepository> {
        coEvery { listReferencedImageFileFullPaths() } returns Result.success(emptyList())
    }
    private val melodyProjectRepository = mockk<MelodyProjectRepository> {
        every { observeSavingProjectIds() } returns flowOf(emptySet())
        coEvery { deleteUnusedMaterials() } returns Result.success(0)
    }
    private val appLog = mockk<AppLog>(relaxed = true)

    private fun useCase() = CleanupAnomalousDataUseCase(
        audioMediaRepository,
        playlistRepository,
        audioEditRepository,
        thumbnailEditRepository,
        melodyProjectRepository,
        appLog,
    )

    @Test
    fun `멜로디 음원을 정리하지 못해도 나머지 정리 결과는 알린다`() = runTest {
        every { audioEditRepository.observeSavingAudioMediaIds() } returns flowOf(emptySet())
        coEvery { audioMediaRepository.listAudioAndImageFileFullPaths() } returns Result.success(listOf("/주인없는.webp"))
        coEvery { melodyProjectRepository.deleteUnusedMaterials() } returns Result.failure(IllegalStateException())

        assertEquals(1, useCase()().getOrThrow())
    }

    @Test
    fun `편집본을 저장하는 중이면 참조 없는 파일을 지우지 않는다`() = runTest {
        every { audioEditRepository.observeSavingAudioMediaIds() } returns flowOf(setOf(7))
        coEvery { audioMediaRepository.listAudioAndImageFileFullPaths() } returns Result.success(listOf("/rendering.m4a"))

        assertEquals(0, useCase()().getOrThrow())

        coVerify(exactly = 0) { audioMediaRepository.deleteFileAtFullPath(any()) }
    }

    @Test
    fun `멜로디를 곡으로 저장하는 중이면 참조 없는 파일을 지우지 않는다`() = runTest {
        every { audioEditRepository.observeSavingAudioMediaIds() } returns flowOf(emptySet())
        every { melodyProjectRepository.observeSavingProjectIds() } returns flowOf(setOf(3))
        coEvery { audioMediaRepository.listAudioAndImageFileFullPaths() } returns Result.success(listOf("/rendering.m4a"))

        useCase()().getOrThrow()

        coVerify(exactly = 0) { audioMediaRepository.deleteFileAtFullPath(any()) }
    }

    @Test
    fun `썸네일을 바꾼 곡은 정본과 고른 파일을 둘 다 남긴다`() = runTest {
        every { audioEditRepository.observeSavingAudioMediaIds() } returns flowOf(emptySet())
        coEvery { audioMediaRepository.getAudioMediaListIncludingSecret() } returns Result.success(listOf(thumbnailChangedMedia))
        coEvery { audioMediaRepository.listAudioAndImageFileFullPaths() } returns
            Result.success(listOf("/audio.m4a", "/origin.webp", "/custom.webp", "/주인없는.webp"))

        useCase()().getOrThrow()

        // 정본은 되돌리기 위해 남겨 두는 것이라 화면이 쓰지 않아도 지우지 않는다.
        coVerify(exactly = 0) { audioMediaRepository.deleteFileAtFullPath("/origin.webp") }
        coVerify(exactly = 0) { audioMediaRepository.deleteFileAtFullPath("/custom.webp") }
        coVerify { audioMediaRepository.deleteFileAtFullPath("/주인없는.webp") }
    }

    @Test
    fun `썸네일 편집 문서가 가리키는 그림은 지우지 않는다`() = runTest {
        every { audioEditRepository.observeSavingAudioMediaIds() } returns flowOf(emptySet())
        coEvery { thumbnailEditRepository.listReferencedImageFileFullPaths() } returns Result.success(listOf("/layer.png"))
        coEvery { audioMediaRepository.listAudioAndImageFileFullPaths() } returns
            Result.success(listOf("/layer.png", "/주인없는.webp"))

        useCase()().getOrThrow()

        coVerify(exactly = 0) { audioMediaRepository.deleteFileAtFullPath("/layer.png") }
        coVerify { audioMediaRepository.deleteFileAtFullPath("/주인없는.webp") }
    }

    @Test
    fun `썸네일 편집 문서의 참조를 읽지 못하면 파일을 지우지 않는다`() = runTest {
        every { audioEditRepository.observeSavingAudioMediaIds() } returns flowOf(emptySet())
        coEvery { thumbnailEditRepository.listReferencedImageFileFullPaths() } returns Result.failure(IllegalStateException())
        coEvery { audioMediaRepository.listAudioAndImageFileFullPaths() } returns Result.success(listOf("/layer.png"))

        assert(useCase()().isFailure)

        coVerify(exactly = 0) { audioMediaRepository.deleteFileAtFullPath(any()) }
    }

    @Test
    fun `연결이 끊긴 곡은 정본과 고른 썸네일을 함께 지운다`() = runTest {
        every { audioEditRepository.observeSavingAudioMediaIds() } returns flowOf(emptySet())
        coEvery { audioMediaRepository.deleteOrphanAudioMedia() } returns Result.success(listOf(thumbnailChangedMedia))

        useCase()().getOrThrow()

        coVerify { audioMediaRepository.deleteFileAtFullPath("/origin.webp") }
        coVerify { audioMediaRepository.deleteFileAtFullPath("/custom.webp") }
    }

    @Test
    fun `연결이 끊긴 곡이 기기의 원본을 가리키면 원본은 지우지 않는다`() = runTest {
        every { audioEditRepository.observeSavingAudioMediaIds() } returns flowOf(emptySet())
        val deviceMedia = thumbnailChangedMedia.copy(audioFile = AudioFile.Device(DEVICE_URI))
        coEvery { audioMediaRepository.deleteOrphanAudioMedia() } returns Result.success(listOf(deviceMedia))

        useCase()().getOrThrow()

        coVerify(exactly = 0) { audioMediaRepository.deleteFileAtFullPath(DEVICE_URI) }
        coVerify { audioMediaRepository.deleteFileAtFullPath("/origin.webp") }
    }
}

private const val DEVICE_URI = "content://media/external_primary/audio/media/7"

private val thumbnailChangedMedia = AudioMedia(
    id = 1,
    source = "source",
    name = "name",
    artist = "artist",
    description = "",
    audioDuration = null,
    audioFile = AudioFile.App("/audio.m4a"),
    imageFileFullPath = "/origin.webp",
    customImageFileFullPath = "/custom.webp",
    createdTime = LocalDateTime(2026, 1, 1, 0, 0),
)
