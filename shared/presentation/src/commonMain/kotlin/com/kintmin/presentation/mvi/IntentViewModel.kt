package com.kintmin.presentation.mvi

import androidx.lifecycle.ViewModel

/**
 * 모든 사용자 액션을 한 입구로 받는다. [ThrottledIntent] 를 붙인 것만 연타를 거른다.
 *
 * 화면 ViewModel 은 이것을 상속하고 [handleIntent] 만 구현한다 — [sendIntent] 를 직접 두면
 * 거르는 자리를 지나치게 되므로 여기서 final 이다.
 *
 * **플랫폼 이벤트 입구는 이것을 쓰지 않는다.** 딥링크·공유받기·백그라운드 전환은 사용자가 누른
 * 것이 아니라 OS 가 보낸 것이고, 같은 링크를 다시 여는 것을 막으면 안 된다.
 */
abstract class IntentViewModel<I : Any> : ViewModel() {

    private val throttle = IntentThrottle()

    fun sendIntent(intent: I) {
        if (intent is ThrottledIntent && throttle.blocks(intent)) return
        handleIntent(intent)
    }

    protected abstract fun handleIntent(intent: I)
}
