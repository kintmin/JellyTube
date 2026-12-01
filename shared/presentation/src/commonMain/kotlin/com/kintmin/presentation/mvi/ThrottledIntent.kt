package com.kintmin.presentation.mvi

/**
 * 두 번 실행되면 중복이 생기거나 되돌릴 수 없는 intent — 만들기·지우기·화면 열기다.
 * **같은 값**이 창 안에 다시 오면 버린다.
 *
 * **기본을 거르는 쪽으로 뒤집지 않는다.** 같은 값이 잇따라 오는 것이 정상인 자리가 많고, 구간
 * 반복 버튼은 **빠르게 두 번 누르는 것이 취소**다(`RepeatRange.CANCEL_WINDOW`). 빠뜨린 자리는
 * "가끔 터치가 안 먹는다" 로 나타나 재현이 어렵다.
 */
interface ThrottledIntent

/**
 * 재생 큐를 건드리는 intent — 틀기·앞·뒤·재생과 멈춤이다. **값이 달라도 서로를 막는다.**
 *
 * 곡이 바뀌면 큐를 다시 구성하고 아트워크를 풀어 거기서 대표색까지 뽑는다. 다른 곡을 잇따라
 * 누르는 것도 그 일을 쌓으므로, 같은 값만 보는 [ThrottledIntent] 로는 막히지 않는다.
 */
interface QueueThrottledIntent : ThrottledIntent
