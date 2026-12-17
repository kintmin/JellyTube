package com.kintmin.domain.audio_media.usecase

import com.kintmin.domain.audio_media.repository.AudioMediaRepository

class FetchAudioFileExtUseCase constructor(
    private val audioMediaRepository: AudioMediaRepository,
) {
    suspend operator fun invoke(location: String): Result<String> = audioMediaRepository.getAudioFileExt(location)
}
