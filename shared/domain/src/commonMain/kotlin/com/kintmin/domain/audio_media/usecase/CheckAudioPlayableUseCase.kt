package com.kintmin.domain.audio_media.usecase

import com.kintmin.domain.audio_media.repository.AudioMediaRepository

/** 눌러서 재생하기 전에 원본을 열어 본다. 열리지 않으면 끊긴 곡으로 기록한다. */
class CheckAudioPlayableUseCase constructor(
    private val audioMediaRepository: AudioMediaRepository,
) {
    /** [playbackDeviceUri] 가 null 이면 앱 파일을 재생하는 곡이라 확인하지 않는다. */
    suspend operator fun invoke(audioMediaId: Int, playbackDeviceUri: String?): Boolean {
        if (playbackDeviceUri == null) return true
        val isPlayable = audioMediaRepository.canReadDeviceAudio(playbackDeviceUri)
        if (!isPlayable) audioMediaRepository.markAudioUnavailable(audioMediaId)
        return isPlayable
    }
}
