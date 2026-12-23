package com.kintmin.domain.melody_studio.usecase

import com.kintmin.domain.melody_studio.model.MelodyAlreadySaving
import com.kintmin.domain.melody_studio.repository.MelodyProjectRepository

class ReserveMelodySaveUseCase constructor(
    private val melodyProjectRepository: MelodyProjectRepository,
) {
    operator fun invoke(projectId: Int): Result<Unit> =
        if (melodyProjectRepository.reserveSaving(projectId)) Result.success(Unit) else Result.failure(MelodyAlreadySaving())
}
