package com.kintmin.data.remote.client.youtube.extract

import kotlinx.serialization.Serializable

/** InnerTube `player` 응답에서 쓰는 필드만. */
@Serializable
internal data class YoutubePlayerResponseDto(
    val playabilityStatus: PlayabilityStatus? = null,
    val videoDetails: VideoDetails? = null,
    val streamingData: StreamingData? = null,
) {
    @Serializable
    data class PlayabilityStatus(val status: String? = null, val reason: String? = null)

    @Serializable
    data class VideoDetails(
        val title: String? = null,
        val lengthSeconds: String? = null,
        val author: String? = null,
        val shortDescription: String? = null,
        val isLive: Boolean = false,
        val thumbnail: Thumbnails? = null,
    )

    @Serializable
    data class Thumbnails(val thumbnails: List<Thumbnail> = emptyList())

    @Serializable
    data class Thumbnail(val url: String, val width: Int = 0)

    @Serializable
    data class StreamingData(
        val adaptiveFormats: List<Format> = emptyList(),
        val hlsManifestUrl: String? = null,
    )

    /** `url` 이 없으면 `signatureCipher` 로 온 것이라 플레이어 JS 없이는 쓸 수 없다. */
    @Serializable
    data class Format(
        val itag: Int,
        val url: String? = null,
        val mimeType: String = "",
        val bitrate: Long = 0,
        val averageBitrate: Long? = null,
        val contentLength: String? = null,
        val isDrc: Boolean = false,
        val drmFamilies: List<String> = emptyList(),
        val audioTrack: AudioTrack? = null,
    )

    @Serializable
    data class AudioTrack(val audioIsDefault: Boolean = false)
}
