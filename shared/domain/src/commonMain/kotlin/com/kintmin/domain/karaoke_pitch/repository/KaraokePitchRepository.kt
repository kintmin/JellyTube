package com.kintmin.domain.karaoke_pitch.repository

import com.kintmin.domain.karaoke_pitch.model.KaraokePitchProgress
import com.kintmin.domain.karaoke_pitch.model.PitchNote
import com.kintmin.domain.karaoke_pitch.model.PitchTrack

interface KaraokePitchRepository {

    /** [audioFileFullPath] 로 분석해 저장한 음표. 없거나 다른 파일로 분석한 것이면 null. */
    suspend fun getSavedNotes(audioMediaId: Int, audioFileFullPath: String): List<PitchNote>?

    suspend fun saveNotes(audioMediaId: Int, audioFileFullPath: String, notes: List<PitchNote>)

    /** 분석 전에 받아야 하는 바이트 수. 다 받아 두었으면 0. */
    suspend fun pendingDownloadBytes(): Long

    /** 필요하면 엔진과 모델을 받은 뒤 음정을 읽는다. [onProgress] 는 다른 스레드에서 불릴 수 있다. */
    suspend fun estimatePitch(
        audioFileFullPath: String,
        onProgress: (KaraokePitchProgress) -> Unit,
    ): PitchTrack
}
