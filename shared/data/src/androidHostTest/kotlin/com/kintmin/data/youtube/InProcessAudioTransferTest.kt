package com.kintmin.data.youtube

import com.kintmin.data.network.model.YoutubeAudioSourceDto
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.utils.io.ByteChannel
import io.ktor.utils.io.writeFully
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import okio.Path.Companion.toOkioPath
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException
import kotlin.random.Random

class InProcessAudioTransferTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val audio = Random(1).nextBytes((RangeChunkPlan.MAX_CHUNK_BYTES * 2 + 1234).toInt())
    private val ranges = mutableListOf<String?>()

    /** [intercept] 가 응답을 돌려주면 그것을 쓰고, null 이면 [respondStatus] 대로 응답한다. */
    private fun transfer(
        intercept: suspend MockRequestHandleScope.(attempt: Int, range: String?) -> HttpResponseData? = { _, _ -> null },
        respondStatus: (attempt: Int) -> HttpStatusCode = { HttpStatusCode.PartialContent },
    ) = InProcessAudioTransfer(
        HttpClient(
            MockEngine { request ->
                val range = request.headers[HttpHeaders.Range]
                ranges += range
                intercept(ranges.size, range)?.let { return@MockEngine it }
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
    fun `크기를 알면 정해진 구간으로 나눠 받는다`() = runTest {
        transfer().transfer(source(fileSize = audio.size.toLong()), destination)

        assertEquals(
            listOf(
                "bytes=0-${RangeChunkPlan.MAX_CHUNK_BYTES - 1}",
                "bytes=${RangeChunkPlan.MAX_CHUNK_BYTES}-${RangeChunkPlan.MAX_CHUNK_BYTES * 2 - 1}",
                "bytes=${RangeChunkPlan.MAX_CHUNK_BYTES * 2}-${audio.size - 1}",
            ),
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

    @Test
    fun `받던 구간이 끊기면 받은 데까지 두고 그 뒤부터 이어 받는다`() = runTest {
        transfer(intercept = { attempt, range ->
            if (attempt != 2) return@transfer null
            val start = range!!.substringAfter('=').substringBefore('-').toInt()
            respond(cutAfter(audio.copyOfRange(start, start + 1000)), HttpStatusCode.PartialContent)
        }).transfer(source(fileSize = audio.size.toLong()), destination)

        assertEquals("bytes=10486760-20972519", ranges[2])
        assertArrayEquals(audio, destination.toFile().readBytes())
    }

    @Test
    fun `연결이 안 되면 다시 받는다`() = runTest {
        transfer(intercept = { attempt, _ -> if (attempt == 1) throw IOException("timeout") else null })
            .transfer(source(fileSize = audio.size.toLong()), destination)

        assertArrayEquals(audio, destination.toFile().readBytes())
    }

    @Test
    fun `진척 없이 계속 끊기면 실패하고 받던 파일을 지운다`() = runTest {
        val error = runCatching {
            transfer(intercept = { _, _ -> throw IOException("timeout") }).transfer(source(fileSize = audio.size.toLong()), destination)
        }.exceptionOrNull()

        assertTrue(error is IOException)
        assertFalse(destination.toFile().exists())
    }

    @Test
    fun `HLS 조각이 끊기면 그 조각만 처음부터 다시 받는다`() = runTest {
        val segments = listOf("https://rr.googlevideo.com/seg/1", "https://rr.googlevideo.com/seg/2")

        transfer(intercept = { attempt, _ -> if (attempt == 2) respond(cutAfter("segm".encodeToByteArray())) else null })
            .transfer(source(fileSize = null, hlsSegmentUrls = segments), destination)

        assertEquals("segment:1;segment:2;", destination.toFile().readText())
    }

    @Test
    fun `가운데 구간에서 범위를 무시하고 통째로 보내 오면 실패한다`() = runTest {
        val error = runCatching {
            transfer { if (it == 1) HttpStatusCode.PartialContent else HttpStatusCode.OK }
                .transfer(source(fileSize = audio.size.toLong()), destination)
        }.exceptionOrNull()

        assertTrue(error != null)
        assertFalse(destination.toFile().exists())
    }

    @Test
    fun `통째로 보내 온 크기가 알던 크기와 다르면 실패한다`() = runTest {
        val error = runCatching {
            transfer { HttpStatusCode.OK }.transfer(source(fileSize = audio.size + 1L), destination)
        }.exceptionOrNull()

        assertTrue(error != null)
        assertFalse(destination.toFile().exists())
    }

    @Test
    fun `빈 HLS 조각이 오면 실패한다`() = runTest {
        val segments = listOf("https://rr.googlevideo.com/seg/1", "https://rr.googlevideo.com/seg/2")

        val error = runCatching {
            transfer(intercept = { attempt, _ -> if (attempt == 2) respond(ByteArray(0)) else null })
                .transfer(source(fileSize = null, hlsSegmentUrls = segments), destination)
        }.exceptionOrNull()

        assertTrue(error != null)
        assertFalse(destination.toFile().exists())
    }

    /** [bytes] 를 보낸 뒤 연결이 끊긴 것처럼 닫힌다. */
    private fun cutAfter(bytes: ByteArray) = ByteChannel().also { channel ->
        @OptIn(DelicateCoroutinesApi::class)
        GlobalScope.launch {
            channel.writeFully(bytes)
            channel.flush()
            delay(10)
            channel.cancel(IOException("Connection reset"))
        }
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
