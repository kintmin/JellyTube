package com.kintmin.domain.melody_studio.usecase

import com.kintmin.domain.melody_studio.model.MelodyProject
import com.kintmin.domain.melody_studio.repository.MelodyProjectRepository
import kotlinx.coroutines.flow.Flow

class FetchMelodyProjectFlowUseCase constructor(
    private val melodyProjectRepository: MelodyProjectRepository,
) {
    operator fun invoke(projectId: Int): Flow<MelodyProject?> = melodyProjectRepository.observeProject(projectId)
}
