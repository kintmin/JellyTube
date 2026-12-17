package com.kintmin.presentation.util

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration.Companion.milliseconds

class Debounce(private val debounceTimeMillis: Long) {

    private var debounceJob: Job? = null
    private val mutex = Mutex()

    suspend operator fun invoke(
        action: suspend () -> Unit,
    ) {
        mutex.withLock {
            debounceJob?.cancel()
            debounceJob = CoroutineScope(currentCoroutineContext()).launch {
                delay(debounceTimeMillis.milliseconds)
                action()
            }
        }
    }
}
