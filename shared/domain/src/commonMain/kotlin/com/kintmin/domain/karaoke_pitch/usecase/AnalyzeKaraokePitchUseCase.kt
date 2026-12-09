package com.kintmin.domain.karaoke_pitch.usecase

import com.kintmin.domain.karaoke_pitch.model.KaraokePitchException
import com.kintmin.domain.karaoke_pitch.model.KaraokePitchProgress
import com.kintmin.domain.karaoke_pitch.repository.KaraokePitchRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow

class AnalyzeKaraokePitchUseCase(
    private val karaokePitchRepository: KaraokePitchRepository,
    private val segmentPitchNotes: SegmentPitchNotesUseCase,
) {

    /** 끝나면 [KaraokePitchProgress.Done] 을 내고, 음표가 없으면 [KaraokePitchException.NoVoice] 로 실패한다. */
    operator fun invoke(audioMediaId: Int, audioFileFullPath: String): Flow<KaraokePitchProgress> = channelFlow {
        val track = karaokePitchRepository.estimatePitch(audioFileFullPath) { trySend(it) }
        val notes = segmentPitchNotes(track)
        if (notes.isEmpty()) throw KaraokePitchException.NoVoice()
        karaokePitchRepository.saveNotes(audioMediaId, audioFileFullPath, notes)
        send(KaraokePitchProgress.Done(notes))
    }
}
