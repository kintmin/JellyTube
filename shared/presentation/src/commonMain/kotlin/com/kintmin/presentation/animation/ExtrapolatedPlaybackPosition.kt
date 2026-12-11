package com.kintmin.presentation.animation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis

/** 폴링이 멈췄을 때 선이 끝없이 달아나지 않게 이만큼까지만 앞으로 민다. */
private const val MAX_EXTRAPOLATION_MS = 500L

/**
 * 폴링으로 받은 [positionMs] 사이를, 재생 중이면 흐른 시간만큼 프레임마다 앞으로 민다.
 * 값 대신 State 를 돌려줘 그리는 자리에서 읽으면 다시 구성되지 않는다.
 */
@Composable
fun rememberExtrapolatedPositionMs(positionMs: Long, isPlaying: Boolean): State<Long> {
    val state = remember { mutableLongStateOf(positionMs) }
    LaunchedEffect(positionMs, isPlaying) {
        state.longValue = positionMs
        if (!isPlaying) return@LaunchedEffect
        val startedAt = withFrameMillis { it }
        while (true) {
            withFrameMillis { now -> state.longValue = positionMs + (now - startedAt).coerceAtMost(MAX_EXTRAPOLATION_MS) }
        }
    }
    return state
}
