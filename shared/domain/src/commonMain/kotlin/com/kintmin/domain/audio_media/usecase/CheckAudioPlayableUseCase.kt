package com.kintmin.domain.audio_media.usecase

import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.audio_media.repository.AudioMediaRepository

/** 눌러서 재생하기 전에 원본을 열어 본다. 열리지 않으면 끊긴 곡으로 기록한다. */
class CheckAudioPlayableUseCase constructor(
    private val audioMediaRepository: AudioMediaRepository,
) {
    suspend operator fun invoke(audioMedia: AudioMedia): Boolean {
        val isPlayable = audioMediaRepository.canReadAudio(audioMedia)
        if (!isPlayable) audioMediaRepository.markAudioUnavailable(audioMedia.id)
        return isPlayable
    }
}
