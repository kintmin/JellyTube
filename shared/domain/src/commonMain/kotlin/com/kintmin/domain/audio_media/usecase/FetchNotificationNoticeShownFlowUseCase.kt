package com.kintmin.domain.audio_media.usecase

import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import kotlinx.coroutines.flow.Flow

class FetchNotificationNoticeShownFlowUseCase(
    private val audioMediaRepository: AudioMediaRepository,
) {
    operator fun invoke(): Flow<Boolean> = audioMediaRepository.getHasShownNotificationNoticeFlow()
}
