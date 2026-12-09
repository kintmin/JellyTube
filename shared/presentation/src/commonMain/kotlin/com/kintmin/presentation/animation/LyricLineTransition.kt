package com.kintmin.presentation.animation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue

private const val LINE_ADVANCE_MS = 350

/** 지금 보이는 가사 줄과, 그 줄로 넘어오는 진행도. [progress] 가 1 이면 넘어오기가 끝났다. */
@Stable
class LyricLineTransition internal constructor(index: Int) {

    var index by mutableIntStateOf(index)
        internal set

    internal val animatable = Animatable(1f)

    val progress: Float get() = animatable.value
}

/**
 * 재생 중에 바로 다음 줄로 넘어갈 때만 넘어오기를 움직인다.
 * 탭이나 이동으로 건너뛰면 그 자리로 바로 바꾼다 — 여러 줄을 건너뛰는데 한 줄 올라가는 움직임을
 * 보이면 실제와 다른 것을 보여 준다.
 */
@Composable
fun rememberLyricLineTransition(activeIndex: Int, isPlaying: Boolean): LyricLineTransition {
    val transition = remember { LyricLineTransition(activeIndex) }
    val currentIsPlaying by rememberUpdatedState(isPlaying)
    LaunchedEffect(activeIndex) {
        if (activeIndex == transition.index) return@LaunchedEffect
        val isAdvance = currentIsPlaying && activeIndex == transition.index + 1
        transition.animatable.snapTo(if (isAdvance) 0f else 1f)
        transition.index = activeIndex
        if (isAdvance) transition.animatable.animateTo(1f, tween(LINE_ADVANCE_MS))
    }
    return transition
}
