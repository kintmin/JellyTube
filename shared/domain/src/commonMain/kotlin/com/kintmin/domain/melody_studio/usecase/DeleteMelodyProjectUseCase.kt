package com.kintmin.domain.melody_studio.usecase

import com.kintmin.domain.melody_studio.repository.MelodyProjectRepository

class DeleteMelodyProjectUseCase constructor(
    private val melodyProjectRepository: MelodyProjectRepository,
) {
    suspend operator fun invoke(projectId: Int): Result<Unit> = melodyProjectRepository.deleteProject(projectId)
}
