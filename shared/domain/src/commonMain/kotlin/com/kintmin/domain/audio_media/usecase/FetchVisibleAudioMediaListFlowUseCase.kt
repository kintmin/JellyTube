package com.kintmin.domain.audio_media.usecase

import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.audio_track.repository.AudioTrackRepository
import com.kintmin.domain.secret_mode.repository.SecretModeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** 플레이리스트를 거치지 않고 곡을 늘어놓는 화면이 쓴다. 비밀 곡은 비밀모드가 켜져 있을 때만 섞인다. */
class FetchVisibleAudioMediaListFlowUseCase(
    private val audioMediaRepository: AudioMediaRepository,
    private val audioTrackRepository: AudioTrackRepository,
    private val secretModeRepository: SecretModeRepository,
) {
    operator fun invoke(): Flow<List<AudioMedia>> = combine(
        audioMediaRepository.getAudioMediaListFlow(),
        audioTrackRepository.getSecretAudioMediaIdListFlow(),
        secretModeRepository.isEnabledFlow,
    ) { audioMediaList, secretIds, isSecretModeEnabled ->
        if (isSecretModeEnabled) return@combine audioMediaList
        val secretIdSet = secretIds.toSet()
        audioMediaList.filterNot { it.id in secretIdSet }
    }
}
