package com.kintmin.data.remote.youtube.extract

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
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

/**
 * yt-dlp 의 `YoutubeTabIE` 가 재생목록을 펼치는 방식과 같다. 첫 페이지는 웹 페이지를 볼 수 없는 영상까지 다시
 * 부른 것이고, 나머지는 WEB 클라이언트의 `browse` continuation 이다. 둘 다 PO token 을 요구하지 않는다.
 *
 * 화면 구조가 바뀌어도 버티도록 렌더러를 경로가 아니라 이름으로 찾는다.
 */
internal class YoutubePlaylistDataSourceImpl(
    private val client: HttpClient,
) : YoutubePlaylistDataSource {

    override suspend fun fetchPlaylist(playlistId: String): Result<YoutubePlaylistDto> = suspendRunCatching {
        val response = client.get(PLAYLIST_URL) {
            parameter("list", playlistId)
            youtubePageHeaders()
        }
        if (!response.status.isSuccess()) error("HTTP Error ${response.status.value}")
        val page = response.bodyAsText()
        val initialData = initialDataOf(page) ?: error("No playlist data in page")
        val clientVersion = CLIENT_VERSION_REGEX.find(page)?.groupValues?.get(1) ?: WEB_CLIENT_VERSION
        val visitorData = visitorDataOf(page)

        val entries = mutableListOf<YoutubePlaylistEntryDto>()
        // 없는 재생목록은 경고만 오므로 다시 부르지 않는다.
        val firstPage = titleOf(initialData)?.let { reloadWithUnavailable(playlistId, clientVersion, visitorData) } ?: initialData
        var continuation = collect(firstPage, entries)
        var pageCount = 1
        while (continuation != null && pageCount < MAX_PAGES) {
            continuation = collect(fetchContinuation(continuation, clientVersion, visitorData), entries)
            pageCount++
        }
        if (entries.isEmpty()) alertOf(initialData)?.let { error(it) }

        YoutubePlaylistDto(title = titleOf(initialData).orEmpty(), entries = entries)
    }

    /** 페이지는 비공개·삭제 영상을 숨긴다. */
    private suspend fun reloadWithUnavailable(playlistId: String, clientVersion: String, visitorData: String?): JsonElement? =
        suspendRunCatching {
            browse(clientVersion, visitorData) {
                put("browseId", "VL$playlistId")
                put("params", SHOW_UNAVAILABLE_PARAMS)
            }
        }.getOrNull()?.takeIf { (it as? JsonObject)?.containsKey("contents") == true }

    private suspend fun fetchContinuation(token: String, clientVersion: String, visitorData: String?): JsonElement =
        browse(clientVersion, visitorData) { put("continuation", token) }

    private suspend fun browse(clientVersion: String, visitorData: String?, request: JsonObjectBuilder.() -> Unit): JsonElement {
        val response = client.post(BROWSE_URL) {
            parameter("prettyPrint", "false")
            youtubePageHeaders()
            headers {
                append("X-YouTube-Client-Name", WEB_CLIENT_NAME_ID)
                append("X-YouTube-Client-Version", clientVersion)
                append("Origin", YOUTUBE_ORIGIN)
                visitorData?.let { append("X-Goog-Visitor-Id", it) }
            }
            val body = buildJsonObject {
                putJsonObject("context") {
                    putJsonObject("client") {
                        put("clientName", "WEB")
                        put("clientVersion", clientVersion)
                        put("hl", "en")
                        put("timeZone", "UTC")
                        put("utcOffsetMinutes", 0)
                    }
                }
                request()
            }
            setBody(TextContent(body.toString(), ContentType.Application.Json))
        }
        if (!response.status.isSuccess()) error("HTTP Error ${response.status.value}")
        return youtubeJson.parseToJsonElement(response.bodyAsText())
    }
}

/** [element] 안의 영상을 [into] 에 더하고 다음 페이지의 continuation 토큰을 돌려준다. */
private fun collect(element: JsonElement, into: MutableList<YoutubePlaylistEntryDto>): String? {
    var continuation: String? = null
    forEachObject(element) { key, value ->
        when (key) {
            "playlistVideoRenderer" -> entryOf(value)?.let(into::add)
            "lockupViewModel" -> lockupEntryOf(value)?.let(into::add)
            "continuationItemRenderer", "continuationItemViewModel" -> continuation = continuation ?: continuationTokenOf(value)
        }
    }
    return continuation
}

/** 마지막 페이지에는 추천 재생목록 선반이 같은 lockup 으로 붙는다. */
private fun lockupEntryOf(lockup: JsonObject): YoutubePlaylistEntryDto? {
    if (lockup.string("contentType") != LOCKUP_CONTENT_TYPE_VIDEO) return null
    val id = lockup.string("contentId") ?: return null
    val title = lockup.objectAt("metadata", "lockupMetadataViewModel", "title")?.string("content").orEmpty()
    return YoutubePlaylistEntryDto(
        id = id,
        title = title,
        durationSeconds = lockupDurationSecondsOf(lockup),
        unavailableReason = UNAVAILABLE_TITLES[title] ?: if (hasLockupMembersOnlyBadge(lockup)) UnavailableReason.MEMBERS else null,
    )
}

/** 길이는 썸네일 배지의 `4:07`·`1:02:03` 글자뿐이다. 라이브·예정 배지는 숫자가 아니라 null 이다. */
private fun lockupDurationSecondsOf(lockup: JsonObject): Long? {
    var seconds: Long? = null
    forEachObject(lockup["contentImage"] ?: return null) { key, badge ->
        if (key == "thumbnailBadgeViewModel" && seconds == null) seconds = badge.string("text")?.let(::clockSecondsOf)
    }
    return seconds
}

private fun clockSecondsOf(text: String): Long? {
    val parts = text.split(':').map { it.toLongOrNull() ?: return null }
    if (parts.size !in 2..3) return null
    return parts.fold(0L) { total, part -> total * 60 + part }
}

/** yt-dlp 의 `_extract_lockup_view_model` 이 구독 전용으로 읽는 배지. */
private fun hasLockupMembersOnlyBadge(lockup: JsonObject): Boolean {
    var found = false
    forEachObject(lockup["metadata"] ?: return false) { key, badge ->
        if (key == "badgeViewModel" && badge.string("badgeStyle") == LOCKUP_MEMBERS_BADGE_STYLE) found = true
    }
    return found
}

private fun entryOf(renderer: JsonObject): YoutubePlaylistEntryDto? {
    val id = renderer.string("videoId") ?: return null
    val title = textOf(renderer["title"]).orEmpty()
    return YoutubePlaylistEntryDto(
        id = id,
        title = title,
        durationSeconds = renderer.string("lengthSeconds")?.toLongOrNull(),
        // 비공개·삭제된 영상도 목록에는 이 제목으로 남는다. 페이지를 영어로 받으므로 제목이 고정이다.
        unavailableReason = UNAVAILABLE_TITLES[title] ?: if (hasMembersOnlyBadge(renderer)) UnavailableReason.MEMBERS else null,
    )
}

/** yt-dlp 의 `_extract_badges` 가 구독 전용으로 읽는 배지. */
private fun hasMembersOnlyBadge(renderer: JsonObject): Boolean {
    var found = false
    forEachObject(renderer["badges"] ?: return false) { key, badge ->
        if (key.endsWith("adgeRenderer") && badge.string("style") in MEMBERS_BADGE_STYLES) found = true
    }
    return found
}

private fun continuationTokenOf(renderer: JsonObject): String? {
    var token: String? = null
    forEachObject(renderer) { key, value -> if (key == "continuationCommand") token = token ?: value.string("token") }
    return token
}

private fun titleOf(initialData: JsonElement): String? =
    initialData.objectAt("metadata", "playlistMetadataRenderer")?.string("title")
        ?: initialData.objectAt("header", "playlistHeaderRenderer")?.let { textOf(it["title"]) }

/** 없는 재생목록이면 영상 대신 이 경고만 온다. */
private fun alertOf(initialData: JsonElement): String? {
    var alert: String? = null
    forEachObject((initialData as? JsonObject)?.get("alerts") ?: return null) { key, value ->
        if (key == "alertRenderer" || key == "alertWithButtonRenderer") alert = alert ?: textOf(value["text"])
    }
    return alert
}

/** `{"simpleText": …}` 또는 `{"runs": [{"text": …}, …]}`. */
private fun textOf(element: JsonElement?): String? {
    val text = element as? JsonObject ?: return null
    text.string("simpleText")?.let { return it }
    val runs = text["runs"] as? JsonArray ?: return null
    return runs.joinToString("") { (it as? JsonObject)?.string("text").orEmpty() }
}

private fun forEachObject(element: JsonElement, action: (key: String, value: JsonObject) -> Unit) {
    when (element) {
        is JsonObject -> element.forEach { (key, value) ->
            if (value is JsonObject) action(key, value)
            forEachObject(value, action)
        }
        is JsonArray -> element.forEach { forEachObject(it, action) }
        else -> Unit
    }
}

private fun JsonElement.objectAt(vararg path: String): JsonObject? =
    path.fold(this as JsonElement?) { current, key -> (current as? JsonObject)?.get(key) } as? JsonObject

private fun JsonObject.string(key: String): String? = (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content

/** `var ytInitialData = {...};` 의 객체. 문자열 안의 괄호를 건너뛰며 짝을 맞춘다. */
internal fun initialDataOf(page: String): JsonElement? {
    val marker = INITIAL_DATA_REGEX.find(page) ?: return null
    val start = marker.range.last
    var depth = 0
    var inString = false
    var escaped = false
    for (i in start until page.length) {
        val ch = page[i]
        when {
            escaped -> escaped = false
            inString && ch == '\\' -> escaped = true
            ch == '"' -> inString = !inString
            inString -> Unit
            ch == '{' -> depth++
            ch == '}' -> if (--depth == 0) return youtubeJson.parseToJsonElement(page.substring(start, i + 1)).jsonObject
        }
    }
    return null
}

private const val PLAYLIST_URL = "$YOUTUBE_ORIGIN/playlist"
private const val BROWSE_URL = "$YOUTUBE_ORIGIN/youtubei/v1/browse"

// 페이지에서 버전을 읽지 못했을 때만 쓴다. 값은 yt-dlp 2026.11.23 의 `INNERTUBE_CLIENTS['web']` 다.
private const val WEB_CLIENT_VERSION = "2.20260708.00.00"
private const val WEB_CLIENT_NAME_ID = "1"

// yt-dlp `_reload_with_unavailable_videos` 의 값. "볼 수 없는 영상 보기" 버튼이 보내는 것과 같다.
private const val SHOW_UNAVAILABLE_PARAMS = "wgYCCAA="

// 한 페이지 100곡. 유튜브 재생목록의 상한이 5000곡이라 넘을 일이 없고, 토큰이 맴돌 때 끊는 자리다.
private const val MAX_PAGES = 60

private val INITIAL_DATA_REGEX = Regex("""ytInitialData"?\]?\s*=\s*\{""")
private val CLIENT_VERSION_REGEX = Regex("\"INNERTUBE_CLIENT_VERSION\":\"([^\"]+)\"")

private val UNAVAILABLE_TITLES = mapOf("[Private video]" to UnavailableReason.PRIVATE, "[Deleted video]" to UnavailableReason.DELETED)
private val MEMBERS_BADGE_STYLES = setOf("BADGE_STYLE_TYPE_MEMBERS_ONLY", "BADGE_STYLE_TYPE_PREMIUM")
private const val LOCKUP_CONTENT_TYPE_VIDEO = "LOCKUP_CONTENT_TYPE_VIDEO"
private const val LOCKUP_MEMBERS_BADGE_STYLE = "BADGE_MEMBERS_ONLY"
