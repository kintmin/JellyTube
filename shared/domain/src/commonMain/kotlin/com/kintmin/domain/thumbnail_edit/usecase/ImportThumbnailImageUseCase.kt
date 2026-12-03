package com.kintmin.domain.thumbnail_edit.usecase

import com.kintmin.domain.thumbnail_edit.model.ImportedThumbnailImage
import com.kintmin.domain.thumbnail_edit.repository.ThumbnailEditRepository

class ImportThumbnailImageUseCase constructor(
    private val thumbnailEditRepository: ThumbnailEditRepository,
) {
    suspend operator fun invoke(imageData: ByteArray, ext: String): Result<ImportedThumbnailImage> =
        thumbnailEditRepository.importImage(imageData = imageData, ext = ext)
}
