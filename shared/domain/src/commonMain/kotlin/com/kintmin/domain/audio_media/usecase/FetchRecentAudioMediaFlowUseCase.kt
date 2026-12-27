package com.kintmin.domain.audio_media.usecase

import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

data class RecentAudioMedia(
    val added: List<AudioMedia>,
    val lyricsEdited: List<AudioMedia>,
    val audioEdited: List<AudioMedia>,
    val thumbnailEdited: List<AudioMedia>,
)

class FetchRecentAudioMediaFlowUseCase(
    private val audioMediaRepository: AudioMediaRepository,
) {
    operator fun invoke(now: Instant = Clock.System.now()): Flow<RecentAudioMedia> {
        val since = now - EDITED_WINDOW
        return combine(
            audioMediaRepository.getRecentlyAddedListFlow(LIMIT),
            audioMediaRepository.getRecentlyLyricsEditedListFlow(since, LIMIT),
            audioMediaRepository.getRecentlyAudioEditedListFlow(since, LIMIT),
            audioMediaRepository.getRecentlyThumbnailEditedListFlow(since, LIMIT),
            ::RecentAudioMedia,
        )
    }

    companion object {
        const val LIMIT = 5
        val EDITED_WINDOW = 7.days
    }
}
