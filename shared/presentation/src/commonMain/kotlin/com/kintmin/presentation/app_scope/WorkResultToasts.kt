package com.kintmin.presentation.app_scope

import com.kintmin.presentation.port.background_work.WorkResultNotice
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * 알림으로 내보내지 못한 작업 결과를 앱 안의 토스트로 돌린다. 쌓아 두지 않는다 — 앱을 보고 있지 않을
 * 때 끝난 결과는 버리고, 실패의 원인은 앱 로그에 남는다.
 *
 * 버릴지는 띄울 때가 아니라 결과가 들어올 때 정한다. iOS 는 서스펜드된 동안 밀린 코루틴을 돌아와서
 * 돌리므로, 띄울 때 보면 앱 밖에서 끝난 결과가 보고 있는 것으로 읽힌다. Android 의 토스트는 앱을
 * 내려도 뜬다.
 */
class WorkResultToasts {
    private val isAppVisible = MutableStateFlow(false)
    private val _notices = MutableSharedFlow<WorkResultNotice>(extraBufferCapacity = 16)
    val notices: SharedFlow<WorkResultNotice> = _notices.asSharedFlow()

    fun onAppVisibilityChanged(isVisible: Boolean) {
        isAppVisible.value = isVisible
    }

    fun show(notice: WorkResultNotice) {
        if (isAppVisible.value) _notices.tryEmit(notice)
    }
}
