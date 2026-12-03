package com.kintmin.domain.thumbnail_edit.usecase

import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditTarget
import com.kintmin.domain.thumbnail_edit.repository.ThumbnailEditRepository
import kotlinx.coroutines.flow.Flow

class ObserveHasThumbnailEditUseCase constructor(
    private val thumbnailEditRepository: ThumbnailEditRepository,
) {
    operator fun invoke(target: ThumbnailEditTarget, targetId: Int): Flow<Boolean> =
        thumbnailEditRepository.observeHasEditDocument(target = target, targetId = targetId)
}
