package com.kintmin.presentation.mvi

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlin.time.TimeMark
import kotlin.time.TimeSource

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
 * [ThrottledIntent] 의 [ThrottledIntent.throttleKey] 가 같은 것이 그 창 안에 다시 오면 버린다.
 * 마커가 없으면 지나간다.
 *
 * **키와 창은 마커가 정한다.** 막는 이유를 새로 들여도 여기는 고치지 않는다.
 *
 * **벽시계를 쓰지 않는다.** OS 가 시각을 보정해 시계가 뒤로 가면 지난 시각이 미래가 되어, 그
 * intent 만 영구히 버려진다.
 */
fun <I : Any> Flow<I>.throttled(
    timeSource: TimeSource = TimeSource.Monotonic,
): Flow<I> = flow {
    var lastKey: Any? = null
    var lastMark: TimeMark? = null

    collect { intent ->
        if (intent !is ThrottledIntent) {
            emit(intent)
            return@collect
        }
        val key = intent.throttleKey
        val mark = lastMark
        if (key == lastKey && mark != null && mark.elapsedNow() < intent.throttleWindow) {
            return@collect
        }

        lastKey = key
        lastMark = timeSource.markNow()
        emit(intent)
    }
}
