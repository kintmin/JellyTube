package com.kintmin.presentation.ui.listening_mode.playback_bar

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kintmin.presentation.animation.animatePlaybackSeconds
import com.kintmin.presentation.extension.to_hh_colon_mm_colon_ss
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.overlayContent
import com.kintmin.presentation.theme.overlayContentFaint
import com.kintmin.presentation.theme.overlayScrim
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** 지금 시각과 가는 줄 하나. 줄 어디든 누르거나 끌어 옮긴다. */
@Composable
fun ListeningModePlaybackBarView(
    isSeekEnabled: Boolean,
    position: Duration,
    duration: Duration,
    onChangeSeek: (Float) -> Unit,
    onFinishSeek: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val totalSeconds = duration.inWholeSeconds.coerceAtLeast(1L).toFloat()
    var isDragging by remember { mutableStateOf(false) }
    var dragSeconds by remember { mutableFloatStateOf(0f) }
    val playingSeconds = animatePlaybackSeconds((position.inWholeMilliseconds / 1000f).coerceIn(0f, totalSeconds), snap = isDragging)
    val shownSeconds = { if (isDragging) dragSeconds else playingSeconds.value }
    // 글자는 초가 바뀔 때만 다시 구성한다. 줄은 그리는 자리에서 읽어 구성 없이 움직인다.
    val shownWholeSeconds by remember { derivedStateOf { shownSeconds().toLong() } }
    val latestOnChange by rememberUpdatedState(onChangeSeek)
    val latestOnFinish by rememberUpdatedState(onFinishSeek)
    val latestTotalSeconds by rememberUpdatedState(totalSeconds)

    Row(
        modifier = modifier.padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = shownWholeSeconds.seconds.to_hh_colon_mm_colon_ss(),
            style = TextStyle(color = overlayContent, fontSize = 13.sp, shadow = Shadow(overlayScrim, blurRadius = 6f)),
        )
        Spacer(modifier = Modifier.width(14.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                // 줄은 가늘어도 손가락이 닿는 높이는 넉넉히 잡는다.
                .height(44.dp)
                .semantics { contentDescription = "재생 위치" }
                // 키에 곡 길이를 두면 끄는 도중 곡이 바뀔 때 제스처가 끊겨 끝내기가 불리지 않는다.
                .then(if (!isSeekEnabled) Modifier else Modifier.pointerInput(Unit) {
                    fun secondsAt(x: Float) = (x / size.width).coerceIn(0f, 1f) * latestTotalSeconds
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        isDragging = true
                        dragSeconds = secondsAt(down.position.x)
                        latestOnChange(dragSeconds)
                        do {
                            val event = awaitPointerEvent()
                            val change = event.changes.first()
                            dragSeconds = secondsAt(change.position.x)
                            latestOnChange(dragSeconds)
                            change.consume()
                        } while (change.pressed)
                        isDragging = false
                        latestOnFinish()
                    }
                }),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val y = size.height / 2
                drawLine(overlayContentFaint, Offset(0f, y), Offset(size.width, y), LINE_WIDTH.toPx(), StrokeCap.Round)
            }
            // 위치는 다시 그리지 않고 레이어를 옮겨 나타낸다 — Android 9 이하의 Compose 레이어는 다시 그릴 때마다 다음
            // 프레임을 한 번 더 그리게 해서, 위치를 따라 다시 그리면 화면 갱신을 줄여도 매 프레임 그려진다.
            val moveToPosition = Modifier
                .fillMaxSize()
                .graphicsLayer { translationX = size.width * (shownSeconds() / latestTotalSeconds) }
            Canvas(
                modifier = Modifier
                    .drawWithContent { clipRect(left = -LINE_WIDTH.toPx() / 2) { this@drawWithContent.drawContent() } }
                    .then(moveToPosition),
            ) {
                val y = size.height / 2
                drawLine(overlayContent, Offset(-size.width, y), Offset(0f, y), LINE_WIDTH.toPx(), StrokeCap.Round)
            }
            Canvas(modifier = moveToPosition) {
                drawCircle(overlayContent, radius = (if (isDragging) 6.dp else 4.dp).toPx(), center = Offset(0f, size.height / 2))
            }
        }
    }
}

private val LINE_WIDTH = 2.dp

@Preview
@Composable
private fun ListeningModePlaybackBarViewPreview() {
    JellyTubeTheme {
        ListeningModePlaybackBarView(
            isSeekEnabled = true,
            position = 72.seconds,
            duration = 228.seconds,
            onChangeSeek = {},
            onFinishSeek = {},
        )
    }
}
