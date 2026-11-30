package com.kintmin.data.python_bridge.model

import com.kintmin.domain.audio_media.model.DownloadFailureCause
import com.kintmin.domain.youtube.model.YoutubePlaylist
import com.kintmin.domain.youtube.model.YoutubePlaylistEntry
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
internal data class YoutubePlaylistDto(
    val title: String = "",
    val entries: List<YoutubePlaylistEntryDto> = emptyList(),
)

@Serializable
internal data class YoutubePlaylistEntryDto(
    val id: String,
    val title: String = "",
    // yt-dlp 는 길이를 소수로 줄 때가 있다.
    val duration: Double? = null,
    val available: Boolean = true,
    @SerialName("unavailable_reason")
    val unavailableReason: String? = null,
)

private val playlistJson = Json { ignoreUnknownKeys = true }

internal fun parseYoutubePlaylist(json: String): YoutubePlaylist {
    val dto = playlistJson.decodeFromString(YoutubePlaylistDto.serializer(), json)
    return YoutubePlaylist(
        title = dto.title,
        entries = dto.entries.map {
            YoutubePlaylistEntry(
                videoId = it.id,
                title = it.title,
                durationSeconds = it.duration?.toLong(),
                unavailableCause = if (it.available) null else it.unavailableCause(),
            )
        },
    )
}

private fun YoutubePlaylistEntryDto.unavailableCause(): DownloadFailureCause = when (unavailableReason) {
    "private" -> DownloadFailureCause.PRIVATE
    "deleted" -> DownloadFailureCause.REMOVED
    "members" -> DownloadFailureCause.MEMBERS_ONLY
    else -> DownloadFailureCause.UNKNOWN
}
