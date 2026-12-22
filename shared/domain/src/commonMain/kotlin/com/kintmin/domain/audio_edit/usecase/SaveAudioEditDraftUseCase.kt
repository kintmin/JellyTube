package com.kintmin.domain.audio_edit.usecase

import com.kintmin.domain.audio_edit.model.AudioEditTimeline
import com.kintmin.domain.audio_edit.repository.AudioEditRepository

/** 재생되는 음원은 바꾸지 않고 편집만 남긴다. */
class SaveAudioEditDraftUseCase constructor(
    private val audioEditRepository: AudioEditRepository,
) {
    suspend operator fun invoke(audioMediaId: Int, timeline: AudioEditTimeline): Result<Unit> =
        audioEditRepository.saveEditTimeline(audioMediaId = audioMediaId, timeline = timeline)
}
