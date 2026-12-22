package com.kintmin.data.repository_impl

import com.kintmin.data.local_db.dao.AudioMediaDao
import com.kintmin.data.local_db.dao.PlaylistDao
import com.kintmin.data.local_db.dao.ThumbnailEditProjectDao
import com.kintmin.data.local_db.dao_facade.AudioMediaFacade
import com.kintmin.data.local_db.mapper.toDocumentJson
import com.kintmin.data.local_db.model.AudioMediaEntity
import com.kintmin.data.local_db.model.AudioMediaThumbnailEditEntity
import com.kintmin.data.local_db.model.PlaylistEntity
import com.kintmin.data.local_file.FileManager
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditDocument
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditSession
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditTarget
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThumbnailEditRepositoryImplTest {

    private val audioMediaFacade = mockk<AudioMediaFacade> {
        coEvery { saveThumbnailEditDocument(any(), any()) } returns Unit
    }
    private val audioMediaDao = mockk<AudioMediaDao>()
    private val playlistDao = mockk<PlaylistDao>(relaxed = true)
    private val thumbnailEditProjectDao = mockk<ThumbnailEditProjectDao>(relaxed = true)
    private val fileManager = mockk<FileManager>(relaxed = true) {
        coEvery { saveEncodedImage(any(), any(), any()) } returns Result.success(Unit)
        coEvery { getImageFileFullPath(any()) } answers { Result.success("/img/${firstArg<String>()}") }
        coEvery { deleteFileAtFullPath(any()) } returns Result.success(Unit)
    }

    private val repository = ThumbnailEditRepositoryImpl(
        thumbnailEditProjectDao = thumbnailEditProjectDao,
        audioMediaDao = audioMediaDao,
        playlistDao = playlistDao,
        audioMediaFacade = audioMediaFacade,
        fileManager = fileManager,
    )

    private fun documentWithBase(fileName: String) =
        ThumbnailEditDocument.fromBaseImage(fileName, imageWidthPx = 512, imageHeightPx = 512)

    @Test
    fun `곡의 바탕이 옛 고른 그림을 가리키면 저장해도 그 파일을 지우지 않는다`() = runTest {
        coEvery { audioMediaFacade.applyCustomImage(1, any()) } returns listOf("옛고른것.webp")

        repository.applyDocument(
            target = ThumbnailEditTarget.AudioMedia,
            targetId = 1,
            document = documentWithBase("옛고른것.webp"),
            imageData = byteArrayOf(1),
            imageExt = "webp",
        ).getOrThrow()

        coVerify(exactly = 0) { fileManager.deleteFileAtFullPath("/img/옛고른것.webp") }
    }

    @Test
    fun `문서가 가리키지 않는 옛 고른 그림은 저장하면 지운다`() = runTest {
        coEvery { audioMediaFacade.applyCustomImage(1, any()) } returns listOf("옛고른것.webp")

        repository.applyDocument(
            target = ThumbnailEditTarget.AudioMedia,
            targetId = 1,
            document = documentWithBase("정본.webp"),
            imageData = byteArrayOf(1),
            imageExt = "webp",
        ).getOrThrow()

        coVerify(exactly = 1) { fileManager.deleteFileAtFullPath("/img/옛고른것.webp") }
    }

    @Test
    fun `플레이리스트의 바탕이 옛 고른 표지를 가리키면 저장해도 그 파일을 지우지 않는다`() = runTest {
        coEvery { playlistDao.getPlaylistById(2) } returns PlaylistEntity(
            id = 2,
            name = "목록",
            description = "",
            audioMediaCount = 0,
            rawPlayTimeDuration = 0L,
            imageFileNameWithExt = "옛표지.webp",
            isCustomImage = true,
        )

        repository.applyDocument(
            target = ThumbnailEditTarget.Playlist,
            targetId = 2,
            document = documentWithBase("옛표지.webp"),
            imageData = byteArrayOf(1),
            imageExt = "webp",
        ).getOrThrow()

        coVerify(exactly = 0) { fileManager.deleteFileAtFullPath("/img/옛표지.webp") }
    }

    private suspend fun openSession(image: String, base: String): ThumbnailEditSession {
        coEvery { thumbnailEditProjectDao.getByAudioMediaId(1) } returns
            AudioMediaThumbnailEditEntity(audioMediaId = 1, documentJson = documentWithBase(base).toDocumentJson())
        coEvery { audioMediaDao.getDataById(1) } returns AudioMediaEntity(
            id = 1, source = "", name = "", artist = "", description = "",
            rawAudioDurationSeconds = null, audioFileNameWithExt = "a.m4a", imageFileNameWithExt = image,
        )
        return repository.fetchEditSession(ThumbnailEditTarget.AudioMedia, 1).getOrThrow()
    }

    @Test
    fun `옮겨 온 곡을 열 때 원본 파일이 있으면 정본과 나눈다`() = runTest {
        coEvery { fileManager.getFileSizeBytes("/img/원본.webp") } returns Result.success(1)
        coEvery { audioMediaFacade.separateOriginalImage(any(), any()) } returns Unit

        openSession(image = "꾸민결과.webp", base = "원본.webp")

        coVerify { audioMediaFacade.separateOriginalImage(1, "원본.webp") }
    }

    @Test
    fun `옮겨 온 곡의 원본 파일이 없으면 되돌릴 수 없다고 알린다`() = runTest {
        coEvery { fileManager.getFileSizeBytes(any()) } returns Result.failure(IllegalStateException())

        assertFalse(openSession(image = "꾸민결과.webp", base = "원본.webp").canRestoreOriginal)
    }

    @Test
    fun `이 기기에서 임시 저장만 한 곡은 되돌릴 수 있다`() = runTest {
        coEvery { fileManager.getFileSizeBytes(any()) } returns Result.failure(IllegalStateException())

        assertTrue(openSession(image = "원본.webp", base = "원본.webp").canRestoreOriginal)
    }

    @Test
    fun `들여온 그림은 저장하기 전에도 참조 목록에 든다`() = runTest {
        coEvery { thumbnailEditProjectDao.getAllForAudioMedia() } returns emptyList()
        coEvery { thumbnailEditProjectDao.getAllForPlaylist() } returns emptyList()

        val imported = repository.importImage(imageData = byteArrayOf(1), ext = "png").getOrThrow()

        // 어느 문서도 이 그림을 가리키지 않지만, 이상 데이터 정리가 지우면 편집 중인 레이어가 사라진다.
        val referenced = repository.listReferencedImageFileFullPaths().getOrThrow()
        assertTrue(imported.fileFullPath in referenced)
    }
}
