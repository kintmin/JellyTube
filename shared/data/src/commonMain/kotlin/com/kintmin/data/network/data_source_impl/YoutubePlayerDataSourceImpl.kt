package com.kintmin.data.network.data_source_impl

import com.kintmin.data.network.data_source.YoutubePlayerDataSource
import com.kintmin.data.network.model.YoutubeAudioSourceDto
import com.kintmin.data.network.model.YoutubePlayerResponse
import com.kintmin.data.youtube.HlsAudioRendition
import com.kintmin.data.youtube.HlsMediaPlaylist
import com.kintmin.domain.common.suspendRunCatching
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.headers
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.content.TextContent
import io.ktor.http.isSuccess
import kotlinx.io.IOException
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

/**
 * 플레이어 JS 도 PO token 도 요구하지 않는 InnerTube 클라이언트만 쓴다. 요청의 모양과 값은
 * yt-dlp 2026.11.23 이 JS 런타임 없이 보내는 것과 같다.
 */
internal class YoutubePlayerDataSourceImpl(
    private val client: HttpClient,
) : YoutubePlayerDataSource {

    override suspend fun extractAudioSource(videoId: String, preferHls: Boolean): Result<YoutubeAudioSourceDto> = suspendRunCatching {
        val visitorData = fetchVisitorData(videoId)
        val failures = mutableListOf<String>()
        for (innertube in CLIENTS) {
            val response = client.post(PLAYER_URL) {
                parameter("prettyPrint", "false")
                youtubePageHeaders()
                headers {
                    set("User-Agent", innertube.userAgent)
                    append("X-YouTube-Client-Name", innertube.clientNameId.toString())
                    append("X-YouTube-Client-Version", innertube.clientVersion)
                    append("Origin", YOUTUBE_ORIGIN)
                    visitorData?.let { append("X-Goog-Visitor-Id", it) }
                }
                setBody(TextContent(playerRequestBody(innertube, videoId), ContentType.Application.Json))
            }
            if (!response.status.isSuccess()) {
                failures += "${innertube.name}: HTTP Error ${response.status.value}"
                continue
            }
            val player = youtubeJson.decodeFromString<YoutubePlayerResponse>(response.bodyAsText())
            // 끝이 없어 받을 수 없다. 다음 클라이언트로 넘겨도 같은 답이다.
            if (player.videoDetails?.isLive == true) error("Live stream is not supported")

            val https = player.bestAudio()?.let {
                player.toDto(checkNotNull(it.url), null, it.itag.toString(), it.contentLength?.toLongOrNull(), innertube.name)
            }
            val source = if (preferHls) {
                player.hlsAudio(innertube.name, failures) ?: https
            } else {
                https ?: player.hlsAudio(innertube.name, failures)
            }
            if (source != null) return@suspendRunCatching source
            val status = player.playabilityStatus
            failures += "${innertube.name}: ${status?.status} ${status?.reason.orEmpty()}".trim()
        }
        error("No playable audio: ${failures.joinToString(" / ")}")
    }

    private suspend fun fetchVisitorData(videoId: String): String? {
        val response = client.get(WATCH_URL) {
            parameter("v", videoId)
            parameter("bpctr", "9999999999")
            parameter("has_verified", "1")
            youtubePageHeaders()
        }
        if (!response.status.isSuccess()) return null
        return visitorDataOf(response.bodyAsText())
    }

    /**
     * 마스터 재생목록의 오디오 전용 렌디션을 골라 그 미디어 재생목록까지 읽는다. 앱이 조각을 받을 수 없으면 null.
     * yt-dlp 처럼 매니페스트를 읽다 끊겨도 추출을 멈추지 않고 다른 형식으로 넘어간다.
     */
    private suspend fun YoutubePlayerResponse.hlsAudio(clientName: String, failures: MutableList<String>): YoutubeAudioSourceDto? {
        val manifestUrl = streamingData?.hlsManifestUrl ?: return null
        // n 챌린지를 풀려면 플레이어 JS 가 필요하다. yt-dlp 도 JS 없이는 이 매니페스트를 버린다.
        if (N_CHALLENGE.containsMatchIn(manifestUrl.substringAfter("://").substringAfter('/'))) return null

        return try {
            readHlsAudio(manifestUrl, clientName, failures)
        } catch (e: IOException) {
            failures += "$clientName: HLS ${e.message}"
            null
        }
    }

    private suspend fun YoutubePlayerResponse.readHlsAudio(manifestUrl: String, clientName: String, failures: MutableList<String>): YoutubeAudioSourceDto? {
        val master = client.get(manifestUrl) { youtubeMediaHeaders() }
        if (!master.status.isSuccess()) {
            failures += "$clientName: HLS manifest HTTP Error ${master.status.value}"
            return null
        }
        val rendition = HlsAudioRendition.best(master.bodyAsText(), baseUrl = manifestUrl) ?: return null

        val media = client.get(rendition.url) { youtubeMediaHeaders() }
        if (!media.status.isSuccess()) {
            failures += "$clientName: HLS playlist HTTP Error ${media.status.value}"
            return null
        }
        val mediaUrl = media.call.request.url.toString()
        val playlist = HlsMediaPlaylist.parse(media.bodyAsText(), baseUrl = mediaUrl)
        if (playlist.unsupportedReason != null) {
            failures += "$clientName: HLS ${playlist.unsupportedReason}"
            return null
        }
        return toDto(mediaUrl, playlist.segmentUrls, rendition.itag.orEmpty(), fileSize = null, clientName)
    }
}

private fun playerRequestBody(innertube: InnertubeClient, videoId: String): String = buildJsonObject {
    putJsonObject("context") {
        putJsonObject("client") {
            innertube.context.forEach { (key, value) -> put(key, value) }
            put("hl", "en")
            put("timeZone", "UTC")
            put("utcOffsetMinutes", 0)
        }
    }
    put("videoId", videoId)
    putJsonObject("playbackContext") {
        putJsonObject("contentPlaybackContext") { put("html5Preference", "HTML5_PREF_WANTS") }
    }
    put("contentCheckOk", true)
    put("racyCheckOk", true)
}.toString()

/** 원어 트랙이 따로 있는 영상은 더빙 트랙도 같은 itag 로 온다. 기본 트랙이 없을 때만 나머지에서 고른다. */
private fun YoutubePlayerResponse.bestAudio(): YoutubePlayerResponse.Format? {
    val candidates = streamingData?.adaptiveFormats.orEmpty().filter {
        it.mimeType.startsWith("audio/mp4") && it.url != null && it.drmFamilies.isEmpty() && !it.isDrc
    }
    return candidates.filter { it.audioTrack?.audioIsDefault != false }
        .ifEmpty { candidates }
        .maxByOrNull { it.averageBitrate ?: it.bitrate }
}

private fun YoutubePlayerResponse.toDto(
    url: String,
    hlsSegmentUrls: List<String>?,
    formatId: String,
    fileSize: Long?,
    clientName: String,
) = YoutubeAudioSourceDto(
    url = url,
    hlsSegmentUrls = hlsSegmentUrls,
    httpHeaders = YOUTUBE_STD_HEADERS,
    formatId = formatId,
    fileSize = fileSize,
    title = videoDetails?.title,
    thumbnailUrl = videoDetails?.thumbnail?.thumbnails?.maxByOrNull { it.width }?.url,
    durationSeconds = videoDetails?.lengthSeconds?.toLongOrNull(),
    uploader = videoDetails?.author,
    description = videoDetails?.shortDescription,
    clientName = clientName,
)

private class InnertubeClient(
    val name: String,
    val clientNameId: Int,
    val context: Map<String, String>,
) {
    val clientVersion: String get() = context.getValue("clientVersion")
    val userAgent: String get() = context.getValue("userAgent")
}

// 값은 yt-dlp 2026.11.23 의 `INNERTUBE_CLIENTS` 다. visionos 는 아동용 영상을 받지 못해 ios_producer 가 뒤를 잇는다.
private val CLIENTS = listOf(
    InnertubeClient(
        name = "visionos",
        clientNameId = 101,
        context = mapOf(
            "clientName" to "VISIONOS",
            "clientVersion" to "1.02",
            "deviceMake" to "Apple",
            "deviceModel" to "RealityDevice17,1",
            "userAgent" to "Mozilla/5.0 (Macintosh; Intel Mac OS X 15_7_3) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/26.0 Safari/605.1.15",
            "osName" to "visionOS",
            "osVersion" to "26.5.23O471",
        ),
    ),
    InnertubeClient(
        name = "ios_producer",
        clientNameId = 92,
        context = mapOf(
            "clientName" to "IOS_PRODUCER",
            "clientVersion" to "0.147.945",
            "deviceMake" to "Apple",
            "deviceModel" to "iPhone16,2",
            "userAgent" to "com.google.ios.youtubeproducer/0.147.945 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)",
            "osName" to "iPhone",
            "osVersion" to "18.3.2.22D82",
        ),
    ),
)

private const val WATCH_URL = "$YOUTUBE_ORIGIN/watch"
private const val PLAYER_URL = "$YOUTUBE_ORIGIN/youtubei/v1/player"

// 플레이어 JS 가 매니페스트 경로에서 n 값을 찾는 패턴과 같다.
private val N_CHALLENGE = Regex("/n/[^/]+/")
