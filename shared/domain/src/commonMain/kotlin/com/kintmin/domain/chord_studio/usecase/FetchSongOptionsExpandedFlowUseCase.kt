package com.kintmin.domain.chord_studio.usecase

import com.kintmin.domain.chord_studio.repository.ChordStudioRepository
import kotlinx.coroutines.flow.Flow

/** 테마에서 시작한 곡을 고치는 줄을 펼쳐 두고 쓰는지. */
class FetchSongOptionsExpandedFlowUseCase constructor(
    private val chordStudioRepository: ChordStudioRepository,
) {
    operator fun invoke(): Flow<Boolean> = chordStudioRepository.getSongOptionsExpandedFlow()
}
