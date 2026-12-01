package com.kintmin.presentation.mvi

import kotlin.time.Clock

/**
 * 손떨림으로 두 번 눌리는 간격만 덮는다.
 *
 * 더 길게 잡으면 의도한 두 번째 누름까지 먹는다 — 구간 반복의 취소 판정이 500ms 라
 * (`RepeatRange.CANCEL_WINDOW`) 그 절반 아래여야 비슷한 자리를 막지 않는다.
 */
private const val DEFAULT_WINDOW_MILLIS = 200L

/**
 * 같은 intent 가 [windowMillis] 안에 다시 오면 버린다.
 *
 * **값이 다른 intent 는 막지 않는다** — 목록에서 다른 곡을 잇따라 누르거나 시간 피커에서 숫자를
 * 바꾸는 것은 정상이다. 그래서 막는 기준이 "클릭" 이 아니라 "같은 값" 이다.
 *
 * 막힌 호출은 시각을 갱신하지 않는다. 갱신하면 누르고 있는 동안 창이 계속 밀려 영구히 막힌다.
 *
 * **메인 스레드에서만 부른다.** 잠금이 없다 — `sendIntent` 는 Compose 와 플랫폼 진입점에서만
 * 불리고 둘 다 메인이다.
 */
class IntentThrottle(
    private val windowMillis: Long = DEFAULT_WINDOW_MILLIS,
    private val currentTimeMillis: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) {

    private var lastIntent: Any? = null
    private var lastAtMillis: Long = Long.MIN_VALUE

    fun blocks(intent: Any): Boolean {
        val now = currentTimeMillis()
        // 첫 호출은 lastIntent 가 null 이라 어떤 intent 와도 같지 않다.
        if (intent == lastIntent && now - lastAtMillis < windowMillis) return true

        lastIntent = intent
        lastAtMillis = now
        return false
    }
}
