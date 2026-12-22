package com.kintmin.domain.melody_studio.usecase

import com.kintmin.domain.melody_studio.repository.MelodyProjectRepository

/** 어느 프로젝트도 쓰지 않는 복사본을 지우고 지운 수를 돌려준다. 열려 있는 음원은 남긴다. */
class DeleteUnusedMelodyMaterialsUseCase constructor(
    private val melodyProjectRepository: MelodyProjectRepository,
) {
    suspend operator fun invoke(): Result<Int> = melodyProjectRepository.deleteUnusedMaterials()
}
