package com.kintmin.domain.karaoke_pitch.repository

import com.kintmin.domain.karaoke_pitch.model.KaraokePitchProgress
import com.kintmin.domain.karaoke_pitch.model.PitchNote
import com.kintmin.domain.karaoke_pitch.model.PitchTrack

interface KaraokePitchRepository {

    suspend fun getSavedNotes(audioMediaId: Int): List<PitchNote>?

    suspend fun saveNotes(audioMediaId: Int, notes: List<PitchNote>)

    suspend fun pendingDownloadBytes(): Long

    suspend fun estimatePitch(
        audioFileFullPath: String,
        onProgress: (KaraokePitchProgress) -> Unit,
    ): PitchTrack
}
