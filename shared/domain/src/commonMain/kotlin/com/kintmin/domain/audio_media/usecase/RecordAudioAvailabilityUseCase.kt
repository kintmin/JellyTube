package com.kintmin.domain.audio_media.usecase

import com.kintmin.domain.audio_media.repository.AudioMediaRepository

/** 재생이 원본을 열지 못했거나 다시 열었을 때 부른다. 앱 소속 곡에는 아무 일도 하지 않는다. */
class RecordAudioAvailabilityUseCase constructor(
    private val audioMediaRepository: AudioMediaRepository,
) {
    suspend operator fun invoke(audioMediaId: Int, isAvailable: Boolean): Result<Unit> =
        if (isAvailable) audioMediaRepository.clearAudioUnavailable(audioMediaId)
        else audioMediaRepository.markAudioUnavailable(audioMediaId)
}
