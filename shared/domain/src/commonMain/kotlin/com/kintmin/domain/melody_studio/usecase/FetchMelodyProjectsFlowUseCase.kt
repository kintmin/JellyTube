package com.kintmin.domain.melody_studio.usecase

import com.kintmin.domain.melody_studio.model.MelodyProjectSummary
import com.kintmin.domain.melody_studio.repository.MelodyProjectRepository
import kotlinx.coroutines.flow.Flow

class FetchMelodyProjectsFlowUseCase constructor(
    private val melodyProjectRepository: MelodyProjectRepository,
) {
    operator fun invoke(): Flow<List<MelodyProjectSummary>> = melodyProjectRepository.observeProjects()
}
