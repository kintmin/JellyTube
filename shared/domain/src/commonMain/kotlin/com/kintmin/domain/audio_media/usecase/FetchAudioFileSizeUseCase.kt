package com.kintmin.domain.audio_media.usecase

import com.kintmin.domain.audio_media.repository.AudioMediaRepository

class FetchAudioFileSizeUseCase constructor(
    private val audioMediaRepository: AudioMediaRepository,
) {
    suspend operator fun invoke(audioFileFullPath: String): Result<Long> =
        audioMediaRepository.getFileSizeBytes(audioFileFullPath)
}
