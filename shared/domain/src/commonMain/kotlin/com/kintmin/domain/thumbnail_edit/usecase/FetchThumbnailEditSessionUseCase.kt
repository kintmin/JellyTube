package com.kintmin.domain.thumbnail_edit.usecase

import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditSession
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditTarget
import com.kintmin.domain.thumbnail_edit.repository.ThumbnailEditRepository

class FetchThumbnailEditSessionUseCase constructor(
    private val thumbnailEditRepository: ThumbnailEditRepository,
) {
    suspend operator fun invoke(target: ThumbnailEditTarget, targetId: Int): Result<ThumbnailEditSession> =
        thumbnailEditRepository.fetchEditSession(target = target, targetId = targetId)
}
