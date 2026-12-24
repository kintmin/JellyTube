package com.kintmin.domain.melody_studio.usecase

import com.kintmin.domain.audio_media.rule.AudioMediaTextLimit
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.domain.melody_studio.repository.MelodyProjectRepository

class CreateMelodyProjectUseCase constructor(
    private val melodyProjectRepository: MelodyProjectRepository,
) {
    suspend operator fun invoke(name: String, score: MelodyScore = MelodyScore()): Result<Int> =
        melodyProjectRepository.createProject(AudioMediaTextLimit.clampName(name.trim()), score)
}
