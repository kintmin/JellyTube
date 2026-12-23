package com.kintmin.domain.melody_studio.usecase

import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.model.MelodySound
import com.kintmin.domain.melody_studio.repository.MelodyProjectRepository
import kotlinx.coroutines.flow.Flow

/** 돌려준 흐름을 수집하는 동안만 음원이 열려 있다. */
class OpenMelodySoundUseCase constructor(
    private val melodyProjectRepository: MelodyProjectRepository,
) {
    operator fun invoke(material: MelodyMaterial): Flow<MelodySound> = melodyProjectRepository.openSound(material)
}
