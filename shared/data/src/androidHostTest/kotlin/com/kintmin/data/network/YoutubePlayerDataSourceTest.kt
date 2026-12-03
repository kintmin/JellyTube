package com.kintmin.data.network

import com.kintmin.data.network.data_source_impl.YoutubePlayerDataSourceImpl
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class YoutubePlayerDataSourceTest {

    private val playerRequests = mutableListOf<HttpRequestData>()

    private fun dataSource(
        watchPage: String = """ytcfg.set({"VISITOR_DATA":"Cgt2aXNpdG9y=="});""",
        playerResponses: Map<String, String>,
        manifests: Map<String, String> = emptyMap(),
        manifestError: Throwable? = null,
    ) = YoutubePlayerDataSourceImpl(
        HttpClient(
            MockEngine { request ->
                if (request.url.encodedPath == "/watch") return@MockEngine respond(watchPage)
                if (request.url.host == MANIFEST_HOST) {
                    manifestError?.let { throw it }
                    return@MockEngine manifests[request.url.encodedPath]?.let { respond(it) } ?: respondError()
                }
                playerRequests += request
                val clientName = request.headers["X-YouTube-Client-Name"]
                playerResponses[clientName]?.let { respond(it) } ?: respondError()
            },
        ),
    )

    private fun MockRequestHandleScope.respondError() = respond("", HttpStatusCode.Forbidden)

    @Test
    fun playerRequest_matchesWhatYtDlpSendsWithoutJsRuntime() = runTest {
        dataSource(playerResponses = mapOf(VISIONOS to playable(audio(140, bitrate = 130_000)))).extractAudioSource("abc123")

        val request = playerRequests.single()
        assertEquals("https://www.youtube.com/youtubei/v1/player?prettyPrint=false", request.url.toString())
        assertEquals("1.02", request.headers["X-YouTube-Client-Version"])
        assertEquals("Cgt2aXNpdG9y==", request.headers["X-Goog-Visitor-Id"])
        assertTrue(request.headers["User-Agent"]!!.contains("Version/26.0 Safari"))

        val body = Json.parseToJsonElement((request.body as TextContent).text).jsonObject
        assertEquals("abc123", body["videoId"]!!.jsonPrimitive.content)
        assertEquals("VISIONOS", body["context"]!!.jsonObject["client"]!!.jsonObject["clientName"]!!.jsonPrimitive.content)
        assertTrue(body["contentCheckOk"]!!.jsonPrimitive.boolean)
    }

    @Test
    fun visitorData_isOmitted_whenWatchPageHasNone() = runTest {
        dataSource(watchPage = "<html></html>", playerResponses = mapOf(VISIONOS to playable(audio(140))))
            .extractAudioSource("abc123")

        assertNull(playerRequests.single().headers["X-Goog-Visitor-Id"])
    }

    @Test
    fun picksHighestBitrateM4a_thatNeedsNoJsAndIsTheDefaultTrack() = runTest {
        val formats = listOf(
            audio(139, bitrate = 48_000),
            audio(140, bitrate = 130_000, contentLength = "3456789"),
            audio(251, bitrate = 160_000, mimeType = "audio/webm; codecs=\"opus\""),
            audio(141, bitrate = 256_000, url = null),
            audio(142, bitrate = 300_000, extra = """"isDrc":true"""),
            audio(143, bitrate = 300_000, extra = """"drmFamilies":["WIDEVINE"]"""),
            audio(144, bitrate = 300_000, extra = """"audioTrack":{"audioIsDefault":false}"""),
        )

        val source = dataSource(playerResponses = mapOf(VISIONOS to playable(*formats.toTypedArray())))
            .extractAudioSource("abc123").getOrThrow()

        assertEquals("140", source.formatId)
        assertEquals(3_456_789L, source.fileSize)
        assertEquals("https://rr.googlevideo.com/140", source.url)
        assertEquals("visionos", source.clientName)
        assertEquals("Title", source.title)
        assertEquals(212L, source.durationSeconds)
        assertEquals("https://i.ytimg.com/large.jpg", source.thumbnailUrl)
        // 쿠키는 youtube.com 에만 간다.
        assertNull(source.httpHeaders["Cookie"])
    }

    @Test
    fun otherTrack_isUsed_whenNoDefaultTrackExists() = runTest {
        val source = dataSource(
            playerResponses = mapOf(VISIONOS to playable(audio(140, extra = """"audioTrack":{"audioIsDefault":false}"""))),
        ).extractAudioSource("abc123").getOrThrow()

        assertEquals("140", source.formatId)
    }

    @Test
    fun fallsBackToIosProducer_whenVisionosHasNoPlayableAudio() = runTest {
        val source = dataSource(
            playerResponses = mapOf(
                VISIONOS to unplayable("UNPLAYABLE", "This video is not available"),
                IOS_PRODUCER to playable(audio(140)),
            ),
        ).extractAudioSource("abc123").getOrThrow()

        assertEquals("ios_producer", source.clientName)
        assertEquals(listOf(VISIONOS, IOS_PRODUCER), playerRequests.map { it.headers["X-YouTube-Client-Name"] })
    }

    @Test
    fun fallsBackToIosProducer_whenVisionosIsRejected() = runTest {
        val source = dataSource(playerResponses = mapOf(IOS_PRODUCER to playable(audio(140))))
            .extractAudioSource("abc123").getOrThrow()

        assertEquals("ios_producer", source.clientName)
    }

    @Test
    fun failure_carriesEveryClientsReason() = runTest {
        val error = dataSource(
            playerResponses = mapOf(IOS_PRODUCER to unplayable("LOGIN_REQUIRED", "Sign in to confirm your age")),
        ).extractAudioSource("abc123").exceptionOrNull()!!

        assertTrue(error.message!!.contains("visionos: HTTP Error 403"))
        assertTrue(error.message!!.contains("ios_producer: LOGIN_REQUIRED Sign in to confirm your age"))
    }

    @Test
    fun liveStream_failsWithoutTryingNextClient() = runTest {
        val live = """{"videoDetails":{"isLive":true},"streamingData":{"adaptiveFormats":[]}}"""

        val result = dataSource(playerResponses = mapOf(VISIONOS to live, IOS_PRODUCER to playable(audio(140))))
            .extractAudioSource("abc123")

        assertTrue(result.isFailure)
        assertEquals(1, playerRequests.size)
    }

    @Test
    fun hls_isUsed_whenNoSingleFileM4aExists() = runTest {
        val source = dataSource(
            playerResponses = mapOf(VISIONOS to playable(audio(140, url = null), hlsManifestUrl = MASTER_URL)),
            manifests = HLS_MANIFESTS,
        ).extractAudioSource("abc123").getOrThrow()

        assertEquals("234", source.formatId)
        assertEquals("aac", source.fileExtension)
        assertNull(source.fileSize)
        assertEquals("https://$MANIFEST_HOST/api/manifest/hls_playlist/itag/234/index.m3u8", source.url)
        assertEquals(listOf("https://rr.googlevideo.com/seg/0", "https://$MANIFEST_HOST/api/manifest/hls_playlist/itag/234/seg/1"), source.hlsSegmentUrls)
    }

    @Test
    fun preferHls_picksHlsEvenWhenM4aExists() = runTest {
        val dataSource = dataSource(
            playerResponses = mapOf(VISIONOS to playable(audio(140), hlsManifestUrl = MASTER_URL)),
            manifests = HLS_MANIFESTS,
        )

        assertEquals("140", dataSource.extractAudioSource("abc123").getOrThrow().formatId)
        assertEquals("234", dataSource.extractAudioSource("abc123", preferHls = true).getOrThrow().formatId)
    }

    @Test
    fun hlsNetworkError_fallsBackToM4a_insteadOfFailingExtraction() = runTest {
        val source = dataSource(
            playerResponses = mapOf(VISIONOS to playable(audio(140), hlsManifestUrl = MASTER_URL)),
            manifestError = IOException("timeout"),
        ).extractAudioSource("abc123", preferHls = true).getOrThrow()

        assertEquals("140", source.formatId)
    }

    @Test
    fun hlsManifestWithNChallenge_isSkipped_becauseItNeedsPlayerJs() = runTest {
        val manifestUrl = "https://$MANIFEST_HOST/api/manifest/hls_variant/n/abcdef/file/index.m3u8"

        val error = dataSource(
            playerResponses = mapOf(VISIONOS to playable(hlsManifestUrl = manifestUrl)),
            manifests = mapOf("/api/manifest/hls_variant/n/abcdef/file/index.m3u8" to MASTER),
        ).extractAudioSource("abc123").exceptionOrNull()!!

        assertTrue(error.message!!.startsWith("No playable audio"))
    }

    private fun audio(
        itag: Int,
        bitrate: Long = 128_000,
        mimeType: String = "audio/mp4; codecs=\"mp4a.40.2\"",
        url: String? = "https://rr.googlevideo.com/$itag",
        contentLength: String? = null,
        extra: String? = null,
    ): String = listOfNotNull(
        """"itag":$itag""",
        """"mimeType":${Json.encodeToString(mimeType)}""",
        """"bitrate":$bitrate""",
        url?.let { """"url":"$it"""" } ?: """"signatureCipher":"s=x&url=y"""",
        contentLength?.let { """"contentLength":"$it"""" },
        extra,
    ).joinToString(",", "{", "}")

    private fun playable(vararg formats: String, hlsManifestUrl: String? = null) = """
        {"playabilityStatus":{"status":"OK"},
         "videoDetails":{"title":"Title","lengthSeconds":"212","author":"Uploader","shortDescription":"Desc",
           "thumbnail":{"thumbnails":[{"url":"https://i.ytimg.com/small.jpg","width":120},{"url":"https://i.ytimg.com/large.jpg","width":1280}]}},
         "streamingData":{"adaptiveFormats":[${formats.joinToString(",")}]${hlsManifestUrl?.let { ",\"hlsManifestUrl\":\"$it\"" }.orEmpty()}}}
    """.trimIndent()

    private fun unplayable(status: String, reason: String) =
        """{"playabilityStatus":{"status":"$status","reason":"$reason"}}"""

    private companion object {
        const val VISIONOS = "101"
        const val IOS_PRODUCER = "92"
        const val MANIFEST_HOST = "manifest.googlevideo.com"
        const val MASTER_URL = "https://$MANIFEST_HOST/api/manifest/hls_variant/file/index.m3u8"

        // 실제 유튜브 마스터 재생목록의 모양. 오디오 렌디션은 EXT-X-MEDIA 로만 온다.
        val MASTER = """
            #EXTM3U
            #EXT-X-INDEPENDENT-SEGMENTS
            #EXT-X-MEDIA:URI="https://$MANIFEST_HOST/api/manifest/hls_playlist/itag/233/index.m3u8",TYPE=AUDIO,GROUP-ID="233",NAME="Default",DEFAULT=YES,AUTOSELECT=YES
            #EXT-X-MEDIA:URI="https://$MANIFEST_HOST/api/manifest/hls_playlist/itag/234/index.m3u8",TYPE=AUDIO,GROUP-ID="234",NAME="Default",DEFAULT=YES,AUTOSELECT=YES
            #EXT-X-STREAM-INF:BANDWIDTH=300000,CODECS="avc1.4d400c,mp4a.40.5",RESOLUTION=256x144,AUDIO="233"
            https://$MANIFEST_HOST/api/manifest/hls_playlist/itag/269/index.m3u8
        """.trimIndent()

        val HLS_MANIFESTS = mapOf(
            "/api/manifest/hls_variant/file/index.m3u8" to MASTER,
            "/api/manifest/hls_playlist/itag/234/index.m3u8" to """
                #EXTM3U
                #EXT-X-VERSION:3
                #EXT-X-PLAYLIST-TYPE:VOD
                #EXT-X-TARGETDURATION:10
                #EXTINF:10.0,
                https://rr.googlevideo.com/seg/0
                #EXTINF:5.0,
                seg/1
                #EXT-X-ENDLIST
            """.trimIndent(),
        )
    }
}
