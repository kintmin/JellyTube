package com.kintmin.domain.chord_studio.usecase

import com.kintmin.domain.chord_studio.repository.ChordStudioRepository

class UpdateSongOptionsExpandedUseCase constructor(
    private val chordStudioRepository: ChordStudioRepository,
) {
    suspend operator fun invoke(isExpanded: Boolean): Result<Unit> = chordStudioRepository.updateSongOptionsExpanded(isExpanded)
}
