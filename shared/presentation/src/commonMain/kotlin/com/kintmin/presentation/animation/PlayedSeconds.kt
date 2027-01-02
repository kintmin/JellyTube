package com.kintmin.presentation.animation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.MotionDurationScale
import kotlinx.coroutines.currentCoroutineContext

private const val NANOS_PER_SECOND = 1e9f

/**
 * 처음 보인 뒤로 [duration] 까지 흐른 시간(초). 건너뛰었거나([isSkipped]), 다른 화면에 다녀왔거나, 기기에서 애니메이션을 껐으면 곧바로
 * [duration] 이다. [onStart] 는 흐르기 시작할 때 한 번만 부른다. 그리는 자리에서 읽으면 다시 구성되지 않는다.
 */
@Composable
fun rememberPlayedSeconds(duration: Float, isSkipped: Boolean = false, onStart: () -> Unit = {}): State<Float> {
    var isPlayed by rememberSaveable { mutableStateOf(false) }
    val seconds = remember { mutableFloatStateOf(if (isPlayed) duration else 0f) }
    LaunchedEffect(isSkipped) {
        if (!isPlayed && !isSkipped && currentCoroutineContext()[MotionDurationScale]?.scaleFactor != 0f) {
            isPlayed = true
            onStart()
            val startedAt = withFrameNanos { it }
            while (seconds.floatValue < duration) {
                withFrameNanos { seconds.floatValue = ((it - startedAt) / NANOS_PER_SECOND).coerceAtMost(duration) }
            }
        }
        isPlayed = true
        seconds.floatValue = duration
    }
    return seconds
}

/**
 * 지켜보지 않고 읽는 시간. 그대로 읽으면 화면이 바뀔 때마다 다시 그려, 스스로 움직이는 무거운 그림이 정한 장수를 넘긴다. 움직이지 않을
 * 때도 끝난 모습은 그려야 해 [end] 에 닿는 것만 지켜본다.
 */
@Composable
fun State<Float>.unobservedUntil(end: Float): () -> Float {
    val isEnded by remember(end) { derivedStateOf { value >= end } }
    return { if (isEnded) end else Snapshot.withoutReadObservation { value } }
}
