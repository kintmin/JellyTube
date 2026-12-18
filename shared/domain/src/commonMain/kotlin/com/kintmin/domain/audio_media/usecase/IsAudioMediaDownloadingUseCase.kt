package com.kintmin.domain.audio_media.usecase

import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.audio_media.rule.SourceKey

/** 주소가 달라도 같은 영상을 받는 중이면 받는 중이다. */
class IsAudioMediaDownloadingUseCase(
    private val audioMediaRepository: AudioMediaRepository,
) {
    operator fun invoke(downloadUrl: String): Boolean = audioMediaRepository.isDownloading(SourceKey.of(downloadUrl))
}
