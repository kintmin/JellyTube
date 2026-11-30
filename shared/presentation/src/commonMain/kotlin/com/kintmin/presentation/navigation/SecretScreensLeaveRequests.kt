package com.kintmin.presentation.navigation

import androidx.lifecycle.Lifecycle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map

/** 걷어야 하고 앱이 보일 때 낸다. 가려진 채 건 이동은 다시 보일 때 화면에 반영되지 않는다. */
internal fun secretScreensLeaveRequests(
    mustLeave: Flow<Boolean>,
    lifecycleState: Flow<Lifecycle.State>,
): Flow<Unit> =
    combine(mustLeave, lifecycleState.map { it.isAtLeast(Lifecycle.State.STARTED) }) { must, isVisible -> must && isVisible }
        .distinctUntilChanged()
        .filter { it }
        .map { }
