package com.kintmin.data.remote.client.data_source_impl

import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.headers
import kotlinx.serialization.json.Json

// yt-dlp 의 `std_headers`. 음원 전송에도 같은 값을 쓴다.
internal val YOUTUBE_STD_HEADERS = mapOf(
    "User-Agent" to "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/154.0.0.0 Safari/537.36",
    "Accept" to "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8",
    "Accept-Language" to "en-us,en;q=0.5",
    "Sec-Fetch-Mode" to "navigate",
)

internal const val YOUTUBE_ORIGIN = "https://www.youtube.com"

// youtube.com 에만 보낸다. 없으면 EU 에서는 페이지가 동의 화면으로 바뀐다.
private const val CONSENT_COOKIE = "SOCS=CAI"

internal fun HttpRequestBuilder.youtubePageHeaders() = headers {
    YOUTUBE_STD_HEADERS.forEach { (name, value) -> append(name, value) }
    append("Cookie", CONSENT_COOKIE)
}

/** googlevideo 로 가는 요청. 쿠키는 싣지 않는다. */
internal fun HttpRequestBuilder.youtubeMediaHeaders() = headers {
    YOUTUBE_STD_HEADERS.forEach { (name, value) -> append(name, value) }
}

private val VISITOR_DATA_REGEX = Regex("\"VISITOR_DATA\":\"([^\"]+)\"")

/** yt-dlp 는 페이지의 방문자 값을 InnerTube 요청에 싣는다. JSON 문자열 안의 값이라 이스케이프를 푼다. */
internal fun visitorDataOf(page: String): String? =
    VISITOR_DATA_REGEX.find(page)?.groupValues?.get(1)?.let { youtubeJson.decodeFromString<String>("\"$it\"") }

internal val youtubeJson = Json { ignoreUnknownKeys = true }
