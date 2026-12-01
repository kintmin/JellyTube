package com.kintmin.presentation.mvi

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlin.time.Clock

/**
 * 손떨림으로 두 번 눌리는 간격만 덮는다. 구간 반복의 취소 판정이 500ms 라
 * (`RepeatRange.CANCEL_WINDOW`) 그 절반 아래여야 비슷한 자리를 막지 않는다.
 */
private const val THROTTLE_WINDOW_MILLIS = 200L

fun <I : Any> Channel<I>.collectIntents(
    scope: CoroutineScope,
    handleIntent: (I) -> Unit,
) {
    receiveAsFlow()
        .throttled()
        .onEach(handleIntent)
        .launchIn(scope)
}

/** 같은 intent 가 [windowMillis] 안에 다시 오면 버린다. [ThrottledIntent] 가 아니면 지나간다. */
fun <I : Any> Flow<I>.throttled(
    windowMillis: Long = THROTTLE_WINDOW_MILLIS,
    currentTimeMillis: () -> Long = { Clock.System.now().toEpochMilliseconds() },
): Flow<I> = flow {
    var lastIntent: Any? = null
    var lastAtMillis = Long.MIN_VALUE

    collect { intent ->
        if (intent !is ThrottledIntent) {
            emit(intent)
            return@collect
        }
        val now = currentTimeMillis()
        if (intent == lastIntent && now - lastAtMillis < windowMillis) return@collect

        lastIntent = intent
        lastAtMillis = now
        emit(intent)
    }
}
