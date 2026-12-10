package com.kintmin.domain.karaoke_pitch.usecase

import com.kintmin.domain.karaoke_pitch.model.PitchNote
import com.kintmin.domain.karaoke_pitch.repository.KaraokePitchRepository

/** 분석 결과를 고친 음표로 덮어쓴다. 분석했던 음표는 남지 않는다. */
class SaveKaraokePitchNotesUseCase(
    private val karaokePitchRepository: KaraokePitchRepository,
) {

    suspend operator fun invoke(audioMediaId: Int, notes: List<PitchNote>) {
        karaokePitchRepository.saveNotes(audioMediaId, notes)
    }
}
