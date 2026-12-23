package com.kintmin.domain.thumbnail_edit.usecase

import com.kintmin.domain.thumbnail_edit.repository.ThumbnailEditRepository

class SaveThumbnailToGalleryUseCase constructor(
    private val thumbnailEditRepository: ThumbnailEditRepository,
) {
    suspend operator fun invoke(imageData: ByteArray, ext: String): Result<Unit> =
        thumbnailEditRepository.saveToGallery(imageData = imageData, ext = ext)
}
