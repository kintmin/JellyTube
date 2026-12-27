package com.kintmin.domain.melody_studio.usecase

import com.kintmin.domain.melody_studio.repository.MelodyProjectRepository

class ReleaseMelodySaveUseCase constructor(
    private val melodyProjectRepository: MelodyProjectRepository,
) {
    operator fun invoke(projectId: Int) = melodyProjectRepository.releaseSaving(projectId)
}
