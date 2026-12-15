package com.kintmin.domain.audio_media.usecase

import com.kintmin.domain.audio_media.model.DeviceAudioFolder
import com.kintmin.domain.audio_media.repository.AudioMediaRepository

class FetchDeviceAudioFoldersUseCase constructor(
    private val audioMediaRepository: AudioMediaRepository,
) {
    suspend operator fun invoke(): Result<List<DeviceAudioFolder>> = audioMediaRepository.listDeviceAudioFolders()
}
