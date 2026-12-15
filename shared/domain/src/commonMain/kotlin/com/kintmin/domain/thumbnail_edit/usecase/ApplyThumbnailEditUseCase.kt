package com.kintmin.domain.thumbnail_edit.usecase

import com.kintmin.domain.audio_media.port.RefreshQueuedAudioMediaInfo
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditDocument
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditTarget
import com.kintmin.domain.thumbnail_edit.repository.ThumbnailEditRepository

class ApplyThumbnailEditUseCase constructor(
    private val thumbnailEditRepository: ThumbnailEditRepository,
    private val refreshQueuedAudioMediaInfo: RefreshQueuedAudioMediaInfo,
) {
    suspend operator fun invoke(
        target: ThumbnailEditTarget,
        targetId: Int,
        document: ThumbnailEditDocument,
        imageData: ByteArray,
        imageExt: String,
    ): Result<Unit> = thumbnailEditRepository.applyDocument(
        target = target,
        targetId = targetId,
        document = document,
        imageData = imageData,
        imageExt = imageExt,
    ).onSuccess {
        if (target == ThumbnailEditTarget.AudioMedia) refreshQueuedAudioMediaInfo(targetId)
    }
}
