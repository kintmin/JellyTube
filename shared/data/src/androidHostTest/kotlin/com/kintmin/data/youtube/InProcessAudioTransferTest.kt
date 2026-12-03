package com.kintmin.data.youtube

import com.kintmin.data.network.model.YoutubeAudioSourceDto
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import okio.Path.Companion.toOkioPath
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import kotlin.random.Random

class InProcessAudioTransferTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val audio = Random(1).nextBytes((RangeChunkPlan.MAX_CHUNK_BYTES * 2 + 1234).toInt())
    private val ranges = mutableListOf<String?>()

    private fun transfer(respondStatus: (attempt: Int) -> HttpStatusCode = { HttpStatusCode.PartialContent }) = InProcessAudioTransfer(
        HttpClient(
            MockEngine { request ->
                val range = request.headers[HttpHeaders.Range]
                ranges += range
                val status = respondStatus(ranges.size)
                if (status == HttpStatusCode.OK) return@MockEngine respond(audio, status)
                if (status != HttpStatusCode.PartialContent) return@MockEngine respond("error", status)
                if (range == null) return@MockEngine respond(segmentOf(request.url.encodedPath))
                val start = range.substringAfter('=').substringBefore('-').toInt()
                val end = minOf(range.substringAfter('-').toInt(), audio.size - 1)
                respond(
                    audio.copyOfRange(start, end + 1),
                    status,
                    headersOf(HttpHeaders.ContentRange, "bytes $start-$end/${audio.size}"),
                )
            },
        ),
    )

    private fun segmentOf(path: String) = "segment:${path.substringAfterLast('/')};".encodeToByteArray()

    private val destination get() = tempFolder.root.toOkioPath() / "a.m4a"

    @Test
    fun `크기를 알면 10MiB 구간으로 나눠 받는다`() = runTest {
        transfer().transfer(source(fileSize = audio.size.toLong()), destination)

        assertEquals(
            listOf("bytes=0-10485759", "bytes=10485760-20971519", "bytes=20971520-20972753"),
            ranges,
        )
        assertArrayEquals(audio, destination.toFile().readBytes())
    }

    @Test
    fun `크기를 모르면 첫 응답의 Content-Range 로 알아낸다`() = runTest {
        transfer().transfer(source(fileSize = null), destination)

        assertEquals(3, ranges.size)
        assertArrayEquals(audio, destination.toFile().readBytes())
    }

    @Test
    fun `범위를 무시하고 통째로 보내 오면 그것으로 끝낸다`() = runTest {
        transfer { HttpStatusCode.OK }.transfer(source(fileSize = null), destination)

        assertEquals(1, ranges.size)
        assertArrayEquals(audio, destination.toFile().readBytes())
    }

    @Test
    fun `HLS 는 조각을 차례로 이어 붙인다`() = runTest {
        val segments = listOf("https://rr.googlevideo.com/seg/1", "https://rr.googlevideo.com/seg/2")

        transfer().transfer(source(fileSize = null, hlsSegmentUrls = segments), destination)

        assertEquals("segment:1;segment:2;", destination.toFile().readText())
    }

    @Test
    fun `일시적인 거부는 같은 주소로 다시 받는다`() = runTest {
        transfer { if (it == 1) HttpStatusCode.ServiceUnavailable else HttpStatusCode.PartialContent }
            .transfer(source(fileSize = audio.size.toLong()), destination)

        assertArrayEquals(audio, destination.toFile().readBytes())
    }

    @Test
    fun `주소가 거부되면 상태 코드를 들고 실패하고 받던 파일을 지운다`() = runTest {
        val error = runCatching {
            transfer { if (it == 1) HttpStatusCode.PartialContent else HttpStatusCode.Forbidden }
                .transfer(source(fileSize = audio.size.toLong()), destination)
        }.exceptionOrNull()

        assertTrue(error is TransferRejectedException)
        assertEquals(403, (error as TransferRejectedException).statusCode)
        assertTrue(error.isWorthReextracting)
        assertFalse(destination.toFile().exists())
    }

    private fun source(fileSize: Long?, hlsSegmentUrls: List<String>? = null) = YoutubeAudioSourceDto(
        url = "https://rr.googlevideo.com/videoplayback",
        hlsSegmentUrls = hlsSegmentUrls,
        httpHeaders = mapOf("User-Agent" to "UA"),
        formatId = "140",
        fileSize = fileSize,
        title = null,
        thumbnailUrl = null,
        durationSeconds = null,
        uploader = null,
        description = null,
        clientName = "visionos",
    )
}
