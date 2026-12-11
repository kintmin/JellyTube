package com.kintmin.jellytube.service

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

/** 넣은 순서대로 하나씩 끝낸다. 앞의 쓰기가 suspend 하는 동안 뒤의 쓰기가 먼저 끝나지 않는다. */
class SequentialWriter(scope: CoroutineScope) {

    private val queue = Channel<suspend () -> Unit>(Channel.UNLIMITED)

    init {
        scope.launch { for (write in queue) write() }
    }

    fun enqueue(write: suspend () -> Unit) {
        queue.trySend(write)
    }
}
