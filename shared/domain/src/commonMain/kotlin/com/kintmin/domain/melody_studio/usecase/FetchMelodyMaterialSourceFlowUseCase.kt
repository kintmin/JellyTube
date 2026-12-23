package com.kintmin.domain.melody_studio.usecase

import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.model.MelodyMaterialSource
import com.kintmin.domain.melody_studio.repository.MelodyProjectRepository
import kotlinx.coroutines.flow.Flow

class FetchMelodyMaterialSourceFlowUseCase constructor(
    private val melodyProjectRepository: MelodyProjectRepository,
) {
    operator fun invoke(material: MelodyMaterial): Flow<MelodyMaterialSource?> =
        melodyProjectRepository.observeMaterialSource(material)
}
