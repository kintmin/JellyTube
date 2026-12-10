package com.kintmin.domain.audio_media.usecase

import com.kintmin.domain.audio_media.model.ImageFileInfo
import com.kintmin.domain.audio_media.repository.AudioMediaRepository

class FetchImageFileInfoUseCase constructor(
    private val audioMediaRepository: AudioMediaRepository,
) {
    suspend operator fun invoke(imageFileFullPath: String): Result<ImageFileInfo> =
        audioMediaRepository.getImageFileInfo(imageFileFullPath)
}
