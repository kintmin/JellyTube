package com.kintmin.presentation.app_scope

import com.kintmin.presentation.port.background_work.WorkResultNotice
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * 알림으로 내보내지 못한 작업 결과를 앱 안의 토스트로 돌린다. 쌓아 두지 않는다 — 앱을 보고 있지 않을
 * 때 끝난 결과는 버리고, 실패의 원인은 앱 로그에 남는다.
 */
class WorkResultToasts {
    private val _notices = MutableSharedFlow<WorkResultNotice>(extraBufferCapacity = 16)
    val notices: SharedFlow<WorkResultNotice> = _notices.asSharedFlow()

    fun show(notice: WorkResultNotice) {
        _notices.tryEmit(notice)
    }
}
