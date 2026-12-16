package com.kintmin.domain.audio_media.usecase

import com.kintmin.domain.audio_media.port.RefreshQueuedAudioMediaInfo
import com.kintmin.domain.audio_media.repository.AudioMediaRepository

class ResetAudioMediaImageUseCase constructor(
    private val audioMediaRepository: AudioMediaRepository,
    private val refreshQueuedAudioMediaInfo: RefreshQueuedAudioMediaInfo,
) {
    suspend operator fun invoke(id: Int): Result<Unit> {
        return audioMediaRepository.clearCustomImage(id).onSuccess { refreshQueuedAudioMediaInfo(id) }
    }
}
