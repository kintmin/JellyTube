package com.kintmin.domain.melody_studio.usecase

import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.melody_studio.repository.MelodyProjectRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * 레이어에 얹을 수 있는 앱의 곡. 비밀 곡은 비밀모드가 켜져 있어도 뺀다.
 * 이 프로젝트로 만든 곡도 뺀다. 다시 저장할 때마다 결과가 재료에 겹쳐 쌓인다.
 */
class FetchMelodySongCandidatesFlowUseCase constructor(
    private val audioMediaRepository: AudioMediaRepository,
    private val melodyProjectRepository: MelodyProjectRepository,
) {
    operator fun invoke(projectId: Int): Flow<List<AudioMedia>> = combine(
        audioMediaRepository.getAudioMediaListBySecretFlow(),
        melodyProjectRepository.observeProjectIdByAudioMediaId(),
    ) { songs, projectIds -> songs.general.filter { projectIds[it.id] != projectId } }
}
