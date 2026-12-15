package com.kintmin.data.remote.client.youtube.extract

import com.kintmin.domain.audio_media.model.DownloadFailureCause
import com.kintmin.domain.youtube.model.YoutubePlaylist
import com.kintmin.domain.youtube.model.YoutubePlaylistEntry

internal data class YoutubePlaylistDto(
    val title: String,
    val entries: List<YoutubePlaylistEntryDto>,
)

internal data class YoutubePlaylistEntryDto(
    val id: String,
    val title: String,
    val durationSeconds: Long?,
    /** null 이면 받을 수 있다. */
    val unavailableReason: UnavailableReason?,
)

internal enum class UnavailableReason { PRIVATE, DELETED, MEMBERS }

internal fun YoutubePlaylistDto.toDomain() = YoutubePlaylist(
    title = title,
    entries = entries.map {
        YoutubePlaylistEntry(
            videoId = it.id,
            title = it.title,
            durationSeconds = it.durationSeconds,
            unavailableCause = when (it.unavailableReason) {
                null -> null
                UnavailableReason.PRIVATE -> DownloadFailureCause.PRIVATE
                UnavailableReason.DELETED -> DownloadFailureCause.REMOVED
                UnavailableReason.MEMBERS -> DownloadFailureCause.MEMBERS_ONLY
            },
        )
    },
)
