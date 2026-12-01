package com.kintmin.presentation.mvi

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/** 사람이 내는 더블탭 간격. 안드로이드가 두 번 누름으로 보는 한계와 같다. */
private val THROTTLE_WINDOW = 300.milliseconds

fun <I : Any> Channel<I>.collectIntents(
    scope: CoroutineScope,
    handleIntent: (I) -> Unit,
) {
    receiveAsFlow()
        .throttled()
        .onEach(handleIntent)
        .launchIn(scope)
}

/**
 * 같은 intent 가 [window] 안에 다시 오면 버린다. [ThrottledIntent] 가 아니면 지나간다.
 *
 * **벽시계를 쓰지 않는다.** OS 가 시각을 보정해 시계가 뒤로 가면 지난 시각이 미래가 되어, 그
 * intent 만 영구히 버려진다.
 */
fun <I : Any> Flow<I>.throttled(
    window: Duration = THROTTLE_WINDOW,
    timeSource: TimeSource = TimeSource.Monotonic,
): Flow<I> = flow {
    var lastIntent: Any? = null
    var lastMark: TimeMark? = null

    collect { intent ->
        if (intent !is ThrottledIntent) {
            emit(intent)
            return@collect
        }
        val mark = lastMark
        if (intent == lastIntent && mark != null && mark.elapsedNow() < window) return@collect

        lastIntent = intent
        lastMark = timeSource.markNow()
        emit(intent)
    }
}
