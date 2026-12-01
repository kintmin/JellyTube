package com.kintmin.presentation.mvi

/**
 * 손떨림으로 두 번 들어오면 곤란한 intent. 붙인 것만 [throttled] 가 거른다.
 *
 * **기본을 거르는 쪽으로 뒤집지 않는다.** 같은 값이 잇따라 오는 것이 정상인 자리가 많고, 구간
 * 반복 버튼은 **빠르게 두 번 누르는 것이 취소**다(`RepeatRange.CANCEL_WINDOW`). 빠뜨린 자리는
 * "가끔 터치가 안 먹는다" 로 나타나 재현이 어렵다.
 */
interface ThrottledIntent
