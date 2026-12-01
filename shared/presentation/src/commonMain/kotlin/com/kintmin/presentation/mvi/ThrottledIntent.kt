package com.kintmin.presentation.mvi

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** 손떨림으로 두 번 눌리는 간격만 덮는다. 이 축은 애니메이션과 무관하다. */
private val DEFAULT_WINDOW = 200.milliseconds

/**
 * 곡이 바뀌는 동안의 아트워크 전환과 같은 길이다(`ARTWORK_TRANSITION_MILLIS`, 우리가 정한 값).
 * 전환이 끝나기 전에 다시 넘긴 것은 결과를 보지 않고 누른 것이다.
 */
private val QUEUE_WINDOW = 500.milliseconds

/**
 * 두 번 실행되면 중복이 생기거나 되돌릴 수 없는 intent — 만들기·지우기·화면 열기다.
 *
 * **기본을 거르는 쪽으로 뒤집지 않는다.** 같은 값이 잇따라 오는 것이 정상인 자리가 많고, 구간
 * 반복 버튼은 **빠르게 두 번 누르는 것이 취소**다(`RepeatRange.CANCEL_WINDOW`). 빠뜨린 자리는
 * "가끔 터치가 안 먹는다" 로 나타나 재현이 어렵다.
 *
 * 막는 이유를 새로 들일 때는 이것을 상속해 [throttleKey] 와 [throttleWindow] 를 덮는다 —
 * 거르는 쪽은 이 둘만 보므로 고치지 않는다.
 */
interface ThrottledIntent {

    /**
     * 기본은 자기 값이라 **같은 동작**만 서로를 막는다.
     *
     * 거르는 쪽은 **마지막으로 통과한 키 하나만** 기억한다. 사이에 다른 키가 끼면 창이 풀린다 —
     * 키마다 들고 있으면 값이 키인 쪽에서 쌓인다.
     */
    val throttleKey: Any get() = this

    val throttleWindow: Duration get() = DEFAULT_WINDOW
}

/**
 * 재생 큐를 건드리는 intent — 틀기·앞·뒤·재생과 멈춤이다. **값이 달라도 서로를 막는다.**
 *
 * 곡이 바뀌면 큐를 다시 구성하고 아트워크를 풀어 거기서 대표색까지 뽑는다. 다른 곡을 잇따라
 * 누르는 것도 그 일을 쌓으므로 키를 값이 아니라 이 마커로 묶는다.
 */
interface QueueThrottledIntent : ThrottledIntent {

    override val throttleKey: Any get() = QueueThrottledIntent::class

    override val throttleWindow: Duration get() = QUEUE_WINDOW
}
