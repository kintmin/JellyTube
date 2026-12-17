package com.kintmin.domain.audio_media.usecase

import com.kintmin.domain.audio_media.port.RefreshQueuedAudioMediaInfo
import com.kintmin.domain.audio_media.repository.AudioMediaRepository

class UpdateAudioMediaUseCase constructor(
    private val audioMediaRepository: AudioMediaRepository,
    private val refreshQueuedAudioMediaInfo: RefreshQueuedAudioMediaInfo,
) {
    suspend operator fun invoke(
        id: Int,
        name: String? = null,
        artist: String? = null,
        description: String? = null,
    ) = audioMediaRepository.updateAudioMedia(
        id = id,
        name = name,
        artist = artist,
        description = description,
    ).onSuccess { refreshQueuedAudioMediaInfo(id) }
}
