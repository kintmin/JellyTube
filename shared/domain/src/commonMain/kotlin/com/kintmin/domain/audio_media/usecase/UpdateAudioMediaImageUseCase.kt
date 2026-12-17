package com.kintmin.domain.audio_media.usecase

import com.kintmin.domain.audio_media.port.RefreshQueuedAudioMediaInfo
import com.kintmin.domain.audio_media.repository.AudioMediaRepository

class UpdateAudioMediaImageUseCase constructor(
    private val audioMediaRepository: AudioMediaRepository,
    private val refreshQueuedAudioMediaInfo: RefreshQueuedAudioMediaInfo,
) {
    suspend operator fun invoke(id: Int, imageData: ByteArray): Result<Unit> {
        return audioMediaRepository.setCustomImage(id, imageData).onSuccess { refreshQueuedAudioMediaInfo(id) }
    }
}
