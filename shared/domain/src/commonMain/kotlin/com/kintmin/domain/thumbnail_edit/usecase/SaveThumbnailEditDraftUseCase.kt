package com.kintmin.domain.thumbnail_edit.usecase

import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditDocument
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditTarget
import com.kintmin.domain.thumbnail_edit.repository.ThumbnailEditRepository

/** 보이는 썸네일은 바꾸지 않고 편집만 남긴다. */
class SaveThumbnailEditDraftUseCase constructor(
    private val thumbnailEditRepository: ThumbnailEditRepository,
) {
    suspend operator fun invoke(
        target: ThumbnailEditTarget,
        targetId: Int,
        document: ThumbnailEditDocument,
    ): Result<Unit> = thumbnailEditRepository.saveDocument(target = target, targetId = targetId, document = document)
}
