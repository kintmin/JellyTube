package com.kintmin.data.network.data_source_impl

import com.kintmin.data.network.data_source.YoutubePlayerDataSource
import com.kintmin.data.network.model.YoutubeAudioSourceDto
import com.kintmin.data.network.model.YoutubePlayerResponse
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
import kotlinx.serialization.json.Json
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

    override suspend fun extractAudioSource(videoId: String): Result<YoutubeAudioSourceDto> = suspendRunCatching {
        val visitorData = fetchVisitorData(videoId)
        val failures = mutableListOf<String>()
        for (innertube in CLIENTS) {
            val response = client.post(PLAYER_URL) {
                parameter("prettyPrint", "false")
                headers {
                    STD_HEADERS.forEach { (name, value) -> append(name, value) }
                    set("User-Agent", innertube.userAgent)
                    append("Cookie", CONSENT_COOKIE)
                    append("X-YouTube-Client-Name", innertube.clientNameId.toString())
                    append("X-YouTube-Client-Version", innertube.clientVersion)
                    append("Origin", ORIGIN)
                    visitorData?.let { append("X-Goog-Visitor-Id", it) }
                }
                setBody(TextContent(playerRequestBody(innertube, videoId), ContentType.Application.Json))
            }
            if (!response.status.isSuccess()) {
                failures += "${innertube.name}: HTTP Error ${response.status.value}"
                continue
            }
            val player = json.decodeFromString<YoutubePlayerResponse>(response.bodyAsText())
            // 끝이 없어 받을 수 없다. 다음 클라이언트로 넘겨도 같은 답이다.
            if (player.videoDetails?.isLive == true) error("Live stream is not supported")

            val format = player.bestAudio()
            if (format != null) return@suspendRunCatching player.toDto(format, innertube.name)
            val status = player.playabilityStatus
            failures += "${innertube.name}: ${status?.status} ${status?.reason.orEmpty()}".trim()
        }
        error("No playable audio: ${failures.joinToString(" / ")}")
    }

    /** yt-dlp 는 watch 페이지의 방문자 값을 player 요청에 싣는다. 없어도 요청은 보낸다. */
    private suspend fun fetchVisitorData(videoId: String): String? {
        val response = client.get(WATCH_URL) {
            parameter("v", videoId)
            parameter("bpctr", "9999999999")
            parameter("has_verified", "1")
            headers {
                STD_HEADERS.forEach { (name, value) -> append(name, value) }
                append("Cookie", CONSENT_COOKIE)
            }
        }
        if (!response.status.isSuccess()) return null
        val raw = VISITOR_DATA_REGEX.find(response.bodyAsText())?.groupValues?.get(1) ?: return null
        // JSON 문자열 안의 값이라 `=` 같은 이스케이프가 섞여 온다.
        return json.decodeFromString<String>("\"$raw\"")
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

private fun YoutubePlayerResponse.toDto(format: YoutubePlayerResponse.Format, clientName: String) = YoutubeAudioSourceDto(
    url = requireNotNull(format.url),
    httpHeaders = STD_HEADERS,
    formatId = format.itag.toString(),
    fileSize = format.contentLength?.toLongOrNull(),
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

// yt-dlp 의 `std_headers`. 음원 전송에도 같은 값을 쓴다.
private val STD_HEADERS = mapOf(
    "User-Agent" to "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/154.0.0.0 Safari/537.36",
    "Accept" to "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8",
    "Accept-Language" to "en-us,en;q=0.5",
    "Sec-Fetch-Mode" to "navigate",
)

// youtube.com 에만 보낸다. 없으면 EU 에서는 watch 페이지가 동의 화면으로 바뀐다.
private const val CONSENT_COOKIE = "SOCS=CAI"

private const val ORIGIN = "https://www.youtube.com"
private const val WATCH_URL = "$ORIGIN/watch"
private const val PLAYER_URL = "$ORIGIN/youtubei/v1/player"
private val VISITOR_DATA_REGEX = Regex("\"VISITOR_DATA\":\"([^\"]+)\"")
private val json = Json { ignoreUnknownKeys = true }
