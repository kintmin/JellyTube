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

/** 손떨림으로 두 번 눌리는 간격만 덮는다. 이 축은 애니메이션과 무관하다. */
private val THROTTLE_WINDOW = 200.milliseconds

/**
 * 곡이 바뀌는 동안의 아트워크 전환과 같은 길이다(`ARTWORK_TRANSITION_MILLIS`, 우리가 정한 값).
 * 전환이 끝나기 전에 다시 넘긴 것은 결과를 보지 않고 누른 것이다.
 */
private val QUEUE_THROTTLE_WINDOW = 500.milliseconds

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
 * [ThrottledIntent] 는 같은 값이, [QueueThrottledIntent] 는 값과 무관하게 서로를 막는다.
 * 마커가 없으면 지나간다.
 *
 * **벽시계를 쓰지 않는다.** OS 가 시각을 보정해 시계가 뒤로 가면 지난 시각이 미래가 되어, 그
 * intent 만 영구히 버려진다.
 */
fun <I : Any> Flow<I>.throttled(
    window: Duration = THROTTLE_WINDOW,
    queueWindow: Duration = QUEUE_THROTTLE_WINDOW,
    timeSource: TimeSource = TimeSource.Monotonic,
): Flow<I> = flow {
    var lastKey: Any? = null
    var lastMark: TimeMark? = null

    collect { intent ->
        if (intent !is ThrottledIntent) {
            emit(intent)
            return@collect
        }
        val isQueue = intent is QueueThrottledIntent
        // 큐 쪽은 값이 달라도 한 창을 쓰므로 키를 마커로 묶는다.
        val key: Any = if (isQueue) QueueThrottledIntent::class else intent
        val mark = lastMark
        if (key == lastKey && mark != null && mark.elapsedNow() < (if (isQueue) queueWindow else window)) {
            return@collect
        }

        lastKey = key
        lastMark = timeSource.markNow()
        emit(intent)
    }
}
