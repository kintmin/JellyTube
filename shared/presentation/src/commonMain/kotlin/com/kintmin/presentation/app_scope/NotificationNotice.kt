package com.kintmin.presentation.app_scope

import com.kintmin.domain.audio_media.usecase.FetchNotificationNoticeShownFlowUseCase
import com.kintmin.domain.audio_media.usecase.MarkNotificationNoticeShownUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * 결과를 알림으로 돌려주는 작업을 처음 시작할 때 알림을 한 번 묻는다. 어느 화면에서 시작하든 같은
 * 질문이라 앱에 하나만 둔다.
 */
class NotificationNotice(
    private val fetchNotificationNoticeShownFlowUseCase: FetchNotificationNoticeShownFlowUseCase,
    private val markNotificationNoticeShownUseCase: MarkNotificationNoticeShownUseCase,
    private val scope: CoroutineScope,
) {
    private val _isVisible = MutableStateFlow(false)
    val isVisible: StateFlow<Boolean> = _isVisible.asStateFlow()

    private val _askRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    /** 권한은 화면만 읽을 수 있다. 앱 루트가 받아 지금 권한을 붙여 [ask] 로 돌려준다. */
    val askRequests: Flow<Unit> = _askRequests

    fun onResultWorkStarted() {
        _askRequests.tryEmit(Unit)
    }

    /**
     * 이미 허용돼 있으면 묻지 않고 물어본 것으로 적는다 — 그래야 사용자가 나중에 알림을 꺼도
     * 다시 묻지 않는다. 끈 것은 사용자의 선택이고, 되돌리는 길은 설정에 둔다.
     */
    fun ask(isGranted: Boolean) {
        scope.launch {
            if (fetchNotificationNoticeShownFlowUseCase().first()) return@launch
            if (isGranted) {
                markNotificationNoticeShownUseCase()
            } else {
                _isVisible.value = true
            }
        }
    }

    /** 물어본 것으로 친다 — 허용했든 미뤘든 다시 띄우지 않는다. */
    fun close() {
        _isVisible.value = false
        scope.launch { markNotificationNoticeShownUseCase() }
    }
}
