package com.kintmin.data.remote.client.youtube.transfer

import com.kintmin.data.local_file.systemFileSystem
import com.kintmin.data.remote.client.youtube.model.YoutubeAudioSourceDto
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
import kotlinx.io.IOException
import okio.Buffer
import okio.BufferedSink
import okio.FileSystem
import okio.Path
import okio.buffer
import okio.use
import kotlin.time.Duration.Companion.seconds

/** 앱 프로세스 안에서 받는다. 실패하면 받던 파일을 지운다. */
internal class InProcessAudioTransfer(
    private val client: HttpClient,
    private val fileSystem: FileSystem = systemFileSystem,
) {

    suspend fun transfer(source: YoutubeAudioSourceDto, destination: Path) {
        try {
            fileSystem.sink(destination).buffer().use { sink ->
                val segmentUrls = source.hlsSegmentUrls
                if (segmentUrls == null) {
                    transferRanges(source, sink)
                } else {
                    segmentUrls.forEach { transferSegment(it, source.httpHeaders, sink) }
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
        var failures = 0
        while (true) {
            val chunk = if (totalBytes == null) RangeChunkPlan.first() else RangeChunkPlan.next(received, totalBytes) ?: break
            val response = Fetched()
            try {
                fetch(source.url, source.httpHeaders, chunk.headerValue, response, sink)
            } catch (e: Exception) {
                received += response.bytes
                totalBytes = totalBytes ?: RangeChunkPlan.parseTotalBytes(response.contentRange)
                // 길이를 모르면 이어 받을 범위를 정할 수 없다.
                if (totalBytes == null && received > 0) throw e
                if (response.bytes > 0) failures = 0
                waitBeforeRetry(e, ++failures)
                continue
            }
            if (response.status == HttpStatusCode.OK) {
                // 범위를 무시하고 통째로 보내 온 것이다. 앞 구간 뒤에 이어 붙이면 파일이 깨진다.
                if (received > 0) error("범위 요청을 무시한 응답입니다")
                received = response.bytes
                totalBytes = totalBytes ?: received
                break
            }
            received += response.bytes
            failures = 0
            totalBytes = totalBytes ?: RangeChunkPlan.parseTotalBytes(response.contentRange) ?: error("음원 길이를 알 수 없습니다")
        }
        if (received == 0L) error("받은 음원이 비어 있습니다")
        if (received != totalBytes) error("받은 크기가 맞지 않습니다 ($received/$totalBytes)")
    }

    /** 조각은 작으므로 다 받은 뒤 쓴다. 끊긴 조각이 파일에 남지 않는다. */
    private suspend fun transferSegment(url: String, httpHeaders: Map<String, String>, sink: BufferedSink) {
        var failures = 0
        while (true) {
            val segment = Buffer()
            try {
                fetch(url, httpHeaders, range = null, Fetched(), segment)
            } catch (e: Exception) {
                waitBeforeRetry(e, ++failures)
                continue
            }
            if (segment.size == 0L) error("빈 HLS 조각입니다")
            sink.writeAll(segment)
            return
        }
    }

    /** 다시 받을 만한 실패면 기다리고, 아니면 [e] 를 던진다. */
    private suspend fun waitBeforeRetry(e: Exception, failures: Int) {
        val delaySeconds = when (e) {
            is TransferRejectedException -> TransferRetryPlan.delaySeconds(failures).takeIf { TransferRetryPlan.isTransient(e.statusCode) }
            is IOException -> TransferRetryPlan.networkDelaySeconds(failures)
            else -> null
        } ?: throw e
        delay(delaySeconds.seconds)
    }

    /** 끊겨도 그때까지 받은 것이 남는다. */
    private class Fetched {
        var status: HttpStatusCode? = null
        var contentRange: String? = null
        var bytes = 0L
    }

    private suspend fun fetch(url: String, httpHeaders: Map<String, String>, range: String?, into: Fetched, sink: BufferedSink) {
        client.prepareGet(url) {
            headers { httpHeaders.forEach { (name, value) -> append(name, value) } }
            range?.let { header(HttpHeaders.Range, it) }
            // 구간 하나가 10MiB 라 느린 망에서는 기본 요청 시간 상한을 넘긴다. 멈춤은 소켓 상한이 잡는다.
            timeout { requestTimeoutMillis = HttpTimeoutConfig.INFINITE_TIMEOUT_MS }
        }.execute { response ->
            if (!response.status.isSuccess()) throw TransferRejectedException(response.status.value)
            into.status = response.status
            into.contentRange = response.headers[HttpHeaders.ContentRange]
            val channel = response.bodyAsChannel()
            val buffer = ByteArray(BUFFER_SIZE)
            while (true) {
                val count = channel.readAvailable(buffer)
                if (count == -1) break
                sink.write(buffer, 0, count)
                into.bytes += count
            }
        }
    }

    private companion object {
        const val BUFFER_SIZE = 64 * 1024
    }
}
