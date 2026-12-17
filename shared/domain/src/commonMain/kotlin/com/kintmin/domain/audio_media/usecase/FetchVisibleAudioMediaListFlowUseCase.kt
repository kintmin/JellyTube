package com.kintmin.domain.audio_media.usecase

import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.secret_mode.repository.SecretModeRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest

/** 플레이리스트를 거치지 않고 곡을 늘어놓는 화면이 쓴다. 비밀 곡은 비밀모드가 켜져 있을 때만 섞인다. */
class FetchVisibleAudioMediaListFlowUseCase(
    private val audioMediaRepository: AudioMediaRepository,
    private val secretModeRepository: SecretModeRepository,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<List<AudioMedia>> = secretModeRepository.isEnabledFlow.flatMapLatest { isEnabled ->
        if (!isEnabled) return@flatMapLatest audioMediaRepository.getGeneralAudioMediaListFlow()
        combine(audioMediaRepository.getGeneralAudioMediaListFlow(), audioMediaRepository.getSecretAudioMediaListFlow()) { general, secret ->
            (general + secret).sortedBy { it.id }
        }
    }
}
