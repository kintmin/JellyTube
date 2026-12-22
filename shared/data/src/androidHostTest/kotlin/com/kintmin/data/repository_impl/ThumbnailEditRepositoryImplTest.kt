package com.kintmin.data.repository_impl

import com.kintmin.data.local_db.dao.AudioMediaDao
import com.kintmin.data.local_db.dao.PlaylistDao
import com.kintmin.data.local_db.dao.ThumbnailEditProjectDao
import com.kintmin.data.local_db.dao_facade.AudioMediaFacade
import com.kintmin.data.local_db.model.PlaylistEntity
import com.kintmin.data.local_file.FileManager
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditDocument
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditTarget
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test

class ThumbnailEditRepositoryImplTest {

    private val audioMediaFacade = mockk<AudioMediaFacade> {
        coEvery { saveThumbnailEditDocument(any(), any()) } returns Unit
    }
    private val playlistDao = mockk<PlaylistDao>(relaxed = true)
    private val thumbnailEditProjectDao = mockk<ThumbnailEditProjectDao>(relaxed = true)
    private val fileManager = mockk<FileManager>(relaxed = true) {
        coEvery { saveEncodedImage(any(), any(), any()) } returns Result.success(Unit)
        coEvery { getImageFileFullPath(any()) } answers { Result.success("/img/${firstArg<String>()}") }
        coEvery { deleteFileAtFullPath(any()) } returns Result.success(Unit)
    }

    private val repository = ThumbnailEditRepositoryImpl(
        thumbnailEditProjectDao = thumbnailEditProjectDao,
        audioMediaDao = mockk<AudioMediaDao>(),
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
