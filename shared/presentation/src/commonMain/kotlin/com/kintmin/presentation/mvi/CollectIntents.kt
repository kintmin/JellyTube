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
 * 손떨림으로 두 번 눌리는 간격만 덮는다.
 *
 * 더 길게 잡으면 의도한 두 번째 누름까지 먹는다 — 구간 반복의 취소 판정이 500ms 라
 * (`RepeatRange.CANCEL_WINDOW`) 그 절반 아래여야 비슷한 자리를 막지 않는다.
 */
private const val THROTTLE_WINDOW_MILLIS = 200L

/**
 * intent 를 받아 [handleIntent] 로 넘긴다. 화면 ViewModel 은 `init` 에서 이것을 부른다.
 *
 * **[handleIntent] 를 suspend 로 두지 않는다.** 수집이 순차라, 기다리는 intent 하나가 뒤의
 * 전부를 막는다 — 오래 걸리는 일은 액션마다 `viewModelScope.launch` 로 띄운다.
 *
 * 앞으로 intent 에 공통으로 걸 일(기록·분석)이 생기면 여기 체인에 더한다. 한 자리에 있어야
 * 하는 것이 있어서다 — 비밀 모드에서 가려야 하는 값이 intent 에 실려 오고, 그 가림이 화면마다
 * 흩어지면 한 곳만 빠져도 샌다.
 */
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
 * 같은 intent 가 [windowMillis] 안에 다시 오면 버린다. [ThrottledIntent] 가 아니면 지나간다.
 *
 * **값이 다른 intent 는 막지 않는다** — 목록에서 다른 곡을 잇따라 누르거나 시간 피커에서 숫자를
 * 바꾸는 것은 정상이다. 그래서 막는 기준이 "클릭" 이 아니라 "같은 값" 이다.
 *
 * 막힌 것은 시각을 갱신하지 않는다. 갱신하면 누르고 있는 동안 창이 계속 밀려 영구히 막힌다.
 */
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
        // 첫 호출은 lastIntent 가 null 이라 어떤 intent 와도 같지 않다.
        if (intent == lastIntent && now - lastAtMillis < windowMillis) return@collect

        lastIntent = intent
        lastAtMillis = now
        emit(intent)
    }
}
