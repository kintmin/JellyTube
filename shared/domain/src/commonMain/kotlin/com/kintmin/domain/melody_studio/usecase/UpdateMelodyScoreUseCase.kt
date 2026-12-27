package com.kintmin.domain.melody_studio.usecase

import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.domain.melody_studio.repository.MelodyProjectRepository

class UpdateMelodyScoreUseCase constructor(
    private val melodyProjectRepository: MelodyProjectRepository,
) {
    suspend operator fun invoke(projectId: Int, score: MelodyScore): Result<Unit> = melodyProjectRepository.updateScore(projectId, score)
}
