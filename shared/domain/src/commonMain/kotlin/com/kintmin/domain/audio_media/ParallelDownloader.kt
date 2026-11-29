package com.kintmin.domain.audio_media

import com.kintmin.domain.common.suspendRunCatching
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

object ParallelDownloader {

    // 유튜브가 한 기기의 동시 요청을 제한한다. 늘리기 전에 실기기에서 429·봇 확인이 나는지 잰다.
    const val DEFAULT_CONCURRENCY = 3

    /** [onDone] 은 한 번에 하나씩 불린다. [shouldRetry] 가 false 인 실패는 다시 받지 않는다. */
    suspend fun <T, R> run(
        items: List<T>,
        concurrency: Int = DEFAULT_CONCURRENCY,
        retryDelay: Duration = 2.seconds,
        shouldRetry: (Throwable) -> Boolean = { true },
        onDone: (doneCount: Int) -> Unit = {},
        block: suspend (T) -> R,
    ): List<Result<R>> = coroutineScope {
        val permits = Semaphore(concurrency)
        val doneLock = Mutex()
        var doneCount = 0
        items.map { item ->
            async {
                // 다시 기다리는 동안은 자리를 내준다.
                val result = permits.withPermit { suspendRunCatching { block(item) } }
                    .takeIf { result -> result.exceptionOrNull()?.let { !shouldRetry(it) } ?: true }
                    ?: run {
                        delay(retryDelay)
                        permits.withPermit { suspendRunCatching { block(item) } }
                    }
                doneLock.withLock { onDone(++doneCount) }
                result
            }
        }.awaitAll()
    }
}
