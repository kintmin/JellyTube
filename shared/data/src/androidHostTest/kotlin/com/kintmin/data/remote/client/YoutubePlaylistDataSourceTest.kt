package com.kintmin.data.remote.client

import com.kintmin.data.remote.client.data_source_impl.YoutubePlaylistDataSourceImpl
import com.kintmin.data.remote.client.youtube.model.UnavailableReason
import com.kintmin.data.remote.client.youtube.model.YoutubePlaylistEntryDto
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class YoutubePlaylistDataSourceTest {

    private val browseRequests = mutableListOf<HttpRequestData>()
    private val reloadRequests = mutableListOf<HttpRequestData>()

    /** [reloaded] 가 없으면 다시 부르기가 실패한다. */
    private fun dataSource(page: String, continuations: List<String> = emptyList(), reloaded: String? = null) = YoutubePlaylistDataSourceImpl(
        HttpClient(
            MockEngine { request ->
                if (request.url.encodedPath == "/playlist") return@MockEngine respond(page)
                if ("params" in bodyOf(request)) {
                    reloadRequests += request
                    return@MockEngine reloaded?.let { respond(it) } ?: respond("", HttpStatusCode.InternalServerError)
                }
                browseRequests += request
                respond(continuations[browseRequests.size - 1])
            },
        ),
    )

    private fun bodyOf(request: HttpRequestData) = Json.parseToJsonElement((request.body as TextContent).text).jsonObject

    @Test
    fun `첫 페이지와 이어지는 페이지의 영상을 순서대로 읽는다`() = runTest {
        val page = page(
            """
            {"metadata":{"playlistMetadataRenderer":{"title":"드라이브 {1}"}},
             "contents":{"twoColumnBrowseResultsRenderer":{"tabs":[{"tabRenderer":{"content":{"playlistVideoListRenderer":{"contents":[
               ${video("a", "곡 \"A\"", lengthSeconds = "215")},
               ${video("b", "[Private video]")},
               ${video("c", "멤버십", badges = """[{"metadataBadgeRenderer":{"style":"BADGE_STYLE_TYPE_MEMBERS_ONLY"}}]""")},
               {"continuationItemRenderer":{"continuationEndpoint":{"continuationCommand":{"token":"NEXT"}}}}
             ]}}}}]}}}
            """,
        )
        val next = """{"onResponseReceivedActions":[{"appendContinuationItemsAction":{"continuationItems":[${video("d", "[Deleted video]")}]}}]}"""

        val playlist = dataSource(page, listOf(next)).fetchPlaylist("PL1").getOrThrow()

        assertEquals("드라이브 {1}", playlist.title)
        assertEquals(
            listOf(
                YoutubePlaylistEntryDto("a", "곡 \"A\"", 215, null),
                YoutubePlaylistEntryDto("b", "[Private video]", null, UnavailableReason.PRIVATE),
                YoutubePlaylistEntryDto("c", "멤버십", null, UnavailableReason.MEMBERS),
                YoutubePlaylistEntryDto("d", "[Deleted video]", null, UnavailableReason.DELETED),
            ),
            playlist.entries,
        )
        val browse = browseRequests.single()
        assertEquals("2.20260101.00.00", browse.headers["X-YouTube-Client-Version"])
        assertEquals("Cgt2aXNpdG9y", browse.headers["X-Goog-Visitor-Id"])
        assertEquals("NEXT", bodyOf(browse)["continuation"]!!.jsonPrimitive.content)
    }

    @Test
    fun `페이지가 숨긴 볼 수 없는 영상까지 다시 불러 받을 수 없는 곡으로 읽는다`() = runTest {
        val page = page(
            """
            {"alerts":[{"alertWithButtonRenderer":{"type":"INFO","text":{"simpleText":"Unavailable videos are hidden"}}}],
             "metadata":{"playlistMetadataRenderer":{"title":"드라이브"}},
             "contents":{"playlistVideoListRenderer":{"contents":[${video("a", "곡 A")}]}}}
            """,
        )
        val reloaded = """{"contents":{"playlistVideoListRenderer":{"contents":[${video("a", "곡 A")},${video("b", "[Private video]")}]}}}"""

        val playlist = dataSource(page, reloaded = reloaded).fetchPlaylist("PL1").getOrThrow()

        assertEquals("드라이브", playlist.title)
        assertEquals(listOf("a", "b"), playlist.entries.map { it.id })
        assertEquals(UnavailableReason.PRIVATE, playlist.entries[1].unavailableReason)
        val reload = bodyOf(reloadRequests.single())
        assertEquals("VLPL1", reload["browseId"]!!.jsonPrimitive.content)
        assertEquals("wgYCCAA=", reload["params"]!!.jsonPrimitive.content)
    }

    @Test
    fun `없는 재생목록은 유튜브의 경고 문구로 실패한다`() = runTest {
        val page = page("""{"alerts":[{"alertRenderer":{"type":"ERROR","text":{"runs":[{"text":"The playlist does not exist."}]}}}]}""")

        val error = dataSource(page).fetchPlaylist("PL1").exceptionOrNull()!!

        assertTrue(error.message!!.contains("The playlist does not exist."))
    }

    private fun page(initialData: String) =
        """<script>ytcfg.set({"INNERTUBE_CLIENT_VERSION":"2.20260101.00.00","VISITOR_DATA":"Cgt2aXNpdG9y"});</script>""" +
            """<script nonce="x">var ytInitialData = ${initialData.trimIndent()};</script><script>var other = {};</script>"""

    private fun video(id: String, title: String, lengthSeconds: String? = null, badges: String? = null) = listOfNotNull(
        """"videoId":"$id"""",
        """"title":{"runs":[{"text":${Json.encodeToString(title)}}]}""",
        lengthSeconds?.let { """"lengthSeconds":"$it"""" },
        badges?.let { """"badges":$it""" },
    ).joinToString(",", """{"playlistVideoRenderer":{""", "}}")
}
