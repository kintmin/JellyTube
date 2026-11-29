package com.kintmin.presentation.navigation

import androidx.lifecycle.Lifecycle
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

/**
 * 화면이 가려진 동안에는 꺼내지 않는다. 가려진 채 건 이동은 다시 보일 때 화면에 반영되지 않는다.
 *
 * 꺼내지 않은 것이 원천에 남아 있어야 하므로 [this] 는 채널처럼 다시 모아도 이어지는 흐름이어야 한다.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun <T> Flow<T>.whileStarted(lifecycleState: Flow<Lifecycle.State>): Flow<T> =
    lifecycleState
        .map { it.isAtLeast(Lifecycle.State.STARTED) }
        .distinctUntilChanged()
        .flatMapLatest { isStarted -> if (isStarted) this else emptyFlow() }
