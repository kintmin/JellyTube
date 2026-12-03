package com.kintmin.data.youtube

import com.kintmin.data.network.model.YoutubeAudioSourceDto
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeoutConfig
import io.ktor.client.plugins.timeout
import io.ktor.client.request.header
import io.ktor.client.request.headers
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.delay
import okio.BufferedSink
import okio.FileSystem
import okio.Path
import okio.buffer
import okio.use

/** 앱 프로세스 안에서 받는다. 실패하면 받던 파일을 지운다. */
internal class InProcessAudioTransfer(
    private val client: HttpClient,
    private val fileSystem: FileSystem = FileSystem.SYSTEM,
) {

    suspend fun transfer(source: YoutubeAudioSourceDto, destination: Path) {
        try {
            fileSystem.sink(destination).buffer().use { sink ->
                val segmentUrls = source.hlsSegmentUrls
                if (segmentUrls == null) {
                    transferRanges(source, sink)
                } else {
                    segmentUrls.forEach { fetch(it, source.httpHeaders, range = null, sink) }
                }
            }
        } catch (e: Throwable) {
            fileSystem.delete(destination)
            throw e
        }
    }

    /** CDN 이 큰 범위를 조이므로 [RangeChunkPlan] 의 구간으로 나눠 차례로 받는다. */
    private suspend fun transferRanges(source: YoutubeAudioSourceDto, sink: BufferedSink) {
        var totalBytes = source.fileSize
        var received = 0L
        var chunk: RangeChunk? = totalBytes?.let { RangeChunkPlan.next(0L, it) } ?: RangeChunkPlan.first()
        while (chunk != null) {
            val response = fetch(source.url, source.httpHeaders, chunk.headerValue, sink)
            received += response.bytes
            // 범위를 무시하고 통째로 보내 온 것이다.
            if (response.status == HttpStatusCode.OK) {
                totalBytes = received
                break
            }
            totalBytes = totalBytes ?: RangeChunkPlan.parseTotalBytes(response.contentRange) ?: error("음원 길이를 알 수 없습니다")
            chunk = RangeChunkPlan.next(received, totalBytes)
        }
        if (received == 0L) error("받은 음원이 비어 있습니다")
        if (received != totalBytes) error("받은 크기가 맞지 않습니다 ($received/$totalBytes)")
    }

    private class Fetched(val status: HttpStatusCode, val contentRange: String?, val bytes: Long)

    private suspend fun fetch(url: String, httpHeaders: Map<String, String>, range: String?, sink: BufferedSink): Fetched {
        var attempt = 0
        while (true) {
            try {
                return client.prepareGet(url) {
                    headers { httpHeaders.forEach { (name, value) -> append(name, value) } }
                    range?.let { header(HttpHeaders.Range, it) }
                    // 구간 하나가 10MiB 라 느린 망에서는 기본 요청 시간 상한을 넘긴다. 멈춤은 소켓 상한이 잡는다.
                    timeout { requestTimeoutMillis = HttpTimeoutConfig.INFINITE_TIMEOUT_MS }
                }.execute { response ->
                    if (!response.status.isSuccess()) throw TransferRejectedException(response.status.value)
                    val channel = response.bodyAsChannel()
                    val buffer = ByteArray(BUFFER_SIZE)
                    var bytes = 0L
                    while (true) {
                        val count = channel.readAvailable(buffer)
                        if (count == -1) break
                        sink.write(buffer, 0, count)
                        bytes += count
                    }
                    Fetched(response.status, response.headers[HttpHeaders.ContentRange], bytes)
                }
            } catch (e: TransferRejectedException) {
                if (!TransferRetryPlan.isTransient(e.statusCode)) throw e
                val delaySeconds = TransferRetryPlan.delaySeconds(++attempt) ?: throw e
                delay((delaySeconds * 1000).toLong())
            }
        }
    }

    private companion object {
        const val BUFFER_SIZE = 64 * 1024
    }
}
