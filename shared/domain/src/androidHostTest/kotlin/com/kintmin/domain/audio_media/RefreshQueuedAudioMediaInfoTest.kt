package com.kintmin.domain.audio_media

import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.audio_media.usecase.ReplaceAudioMediaImageUseCase
import com.kintmin.domain.audio_media.usecase.ResetAudioMediaImageUseCase
import com.kintmin.domain.audio_media.usecase.UpdateAudioMediaImageUseCase
import com.kintmin.domain.audio_media.usecase.UpdateAudioMediaUseCase
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditTarget
import com.kintmin.domain.thumbnail_edit.repository.ThumbnailEditRepository
import com.kintmin.domain.thumbnail_edit.usecase.ApplyThumbnailEditUseCase
import io.mockk.coEvery
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.Test

/** 곡의 제목·그림을 바꾸는 쓰기는 어느 화면에서 왔든 재생 큐도 맞춘다. */
class RefreshQueuedAudioMediaInfoTest {

    private val refresh = mockk<RefreshQueuedAudioMediaInfo>(relaxUnitFun = true)

    private var saved: Result<Unit> = Result.success(Unit)

    private val audioMediaRepository = mockk<AudioMediaRepository> {
        coEvery { updateAudioMedia(any(), any(), any(), any(), any()) } answers { saved }
        coEvery { setCustomImage(any(), any()) } answers { saved }
        coEvery { clearCustomImage(any()) } answers { saved }
        coEvery { replaceImage(any(), any()) } answers { saved }
    }

    private val thumbnailEditRepository = mockk<ThumbnailEditRepository> {
        coEvery { applyDocument(any(), any(), any(), any(), any()) } answers { saved }
    }

    @Test
    fun `이름을 고치면 큐를 맞춘다`() = runTest {
        UpdateAudioMediaUseCase(audioMediaRepository, refresh)(id = 7, name = "새 제목")

        verify { refresh(7) }
    }

    @Test
    fun `사진을 고르면 큐를 맞춘다`() = runTest {
        UpdateAudioMediaImageUseCase(audioMediaRepository, refresh)(7, byteArrayOf(1))

        verify { refresh(7) }
    }

    @Test
    fun `기본 썸네일로 되돌리면 큐를 맞춘다`() = runTest {
        ResetAudioMediaImageUseCase(audioMediaRepository, refresh)(7)

        verify { refresh(7) }
    }

    @Test
    fun `PC 가 보낸 썸네일로 바꾸면 큐를 맞춘다`() = runTest {
        ReplaceAudioMediaImageUseCase(audioMediaRepository, refresh)(7, byteArrayOf(1))

        verify { refresh(7) }
    }

    @Test
    fun `곡의 썸네일을 꾸며 저장하면 큐를 맞춘다`() = runTest {
        applyThumbnailEdit(ThumbnailEditTarget.AudioMedia)

        verify { refresh(7) }
    }

    @Test
    fun `플레이리스트 썸네일을 꾸미면 큐를 건드리지 않는다`() = runTest {
        applyThumbnailEdit(ThumbnailEditTarget.Playlist)

        verify(exactly = 0) { refresh(any()) }
    }

    @Test
    fun `저장에 실패하면 큐를 건드리지 않는다`() = runTest {
        saved = Result.failure(IllegalStateException())

        UpdateAudioMediaUseCase(audioMediaRepository, refresh)(id = 7, name = "새 제목")
        UpdateAudioMediaImageUseCase(audioMediaRepository, refresh)(7, byteArrayOf(1))
        ResetAudioMediaImageUseCase(audioMediaRepository, refresh)(7)
        ReplaceAudioMediaImageUseCase(audioMediaRepository, refresh)(7, byteArrayOf(1))
        applyThumbnailEdit(ThumbnailEditTarget.AudioMedia)

        verify(exactly = 0) { refresh(any()) }
    }

    private suspend fun applyThumbnailEdit(target: ThumbnailEditTarget) =
        ApplyThumbnailEditUseCase(thumbnailEditRepository, refresh)(
            target = target,
            targetId = 7,
            document = mockk(relaxed = true),
            imageData = byteArrayOf(1),
            imageExt = "webp",
        )
}
