package com.kintmin.domain.audio_media.usecase

import com.kintmin.domain.audio_media.repository.AudioMediaRepository

class FetchPickedFolderAudioUseCase constructor(
    private val audioMediaRepository: AudioMediaRepository,
) {
    suspend operator fun invoke(folderId: String): Result<List<String>> = audioMediaRepository.listPickedFolderAudio(folderId)
}
