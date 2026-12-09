package com.kintmin.domain.karaoke_pitch.usecase

import com.kintmin.domain.karaoke_pitch.model.KaraokePitchStatus
import com.kintmin.domain.karaoke_pitch.repository.KaraokePitchRepository

class GetKaraokePitchStatusUseCase(
    private val karaokePitchRepository: KaraokePitchRepository,
) {

    suspend operator fun invoke(audioMediaId: Int, audioFileFullPath: String): KaraokePitchStatus {
        val saved = karaokePitchRepository.getSavedNotes(audioMediaId, audioFileFullPath)
        return if (saved != null) {
            KaraokePitchStatus.Analyzed(saved)
        } else {
            KaraokePitchStatus.NotAnalyzed(karaokePitchRepository.pendingDownloadBytes())
        }
    }
}
