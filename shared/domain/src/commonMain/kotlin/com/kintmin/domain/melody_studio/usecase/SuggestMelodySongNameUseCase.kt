package com.kintmin.domain.melody_studio.usecase

import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.melody_studio.repository.MelodyProjectRepository
import com.kintmin.domain.melody_studio.rule.MelodyProjectName
import kotlinx.coroutines.flow.first

/** 곧바로 곡으로 저장할 때 권할 이름. 비밀 곡과 겹쳐도 번호를 붙이지 않는다. 붙이면 그 곡이 있다는 것이 드러난다. */
class SuggestMelodySongNameUseCase constructor(
    private val audioMediaRepository: AudioMediaRepository,
    private val melodyProjectRepository: MelodyProjectRepository,
) {
    suspend operator fun invoke(title: String?): String {
        val songNames = audioMediaRepository.getAudioMediaListBySecretFlow().first().general.map { it.name }
        val projectNames = melodyProjectRepository.observeUnfinishedProjects().first().map { it.name }
        return MelodyProjectName.suggest(songNames + projectNames, title)
    }
}
