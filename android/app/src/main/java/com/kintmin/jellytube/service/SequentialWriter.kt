package com.kintmin.jellytube.service

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

/**
 * 넣은 순서대로 하나씩 끝낸다. 앞의 쓰기가 suspend 하는 동안 뒤의 쓰기가 먼저 끝나지 않는다.
 * 쓰기 하나가 던져도 다음 쓰기를 계속한다 — 루프가 끝나면 그 뒤 쓰기가 조용히 쌓이기만 한다.
 */
class SequentialWriter(
    scope: CoroutineScope,
    private val onFailure: (Exception) -> Unit,
) {

    private val queue = Channel<suspend () -> Unit>(Channel.UNLIMITED)

    init {
        scope.launch {
            for (write in queue) {
                try {
                    write()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    onFailure(e)
                }
            }
        }
    }

    fun enqueue(write: suspend () -> Unit) {
        queue.trySend(write)
    }
}
