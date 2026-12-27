package com.kintmin.domain.melody_studio.usecase

import com.kintmin.domain.audio_media.rule.AudioMediaTextLimit
import com.kintmin.domain.melody_studio.repository.MelodyProjectRepository

class RenameMelodyProjectUseCase constructor(
    private val melodyProjectRepository: MelodyProjectRepository,
) {
    suspend operator fun invoke(projectId: Int, name: String): Result<Unit> =
        melodyProjectRepository.updateName(projectId, AudioMediaTextLimit.clampName(name.trim()))
}
