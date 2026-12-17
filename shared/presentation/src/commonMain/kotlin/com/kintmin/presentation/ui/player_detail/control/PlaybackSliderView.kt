package com.kintmin.presentation.ui.player_detail.control

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.animation.animatePlaybackSeconds
import com.kintmin.presentation.component.artwork.artworkBackdropFallback
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.ui.player_detail.REPEAT_RANGE_AHEAD_ALPHA

private val TRACK_HEIGHT = 8.dp

/** 손잡이가 없으니 잡았다는 표시를 트랙이 굵어지는 것으로 대신한다. */
private val PRESSED_TRACK_HEIGHT = 12.dp

private val RANGE_MARK_HEIGHT = 16.dp
private val RANGE_MARK_WIDTH = 2.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaybackSliderView(
    playbackSeconds: Long,
    currentPositionSeconds: Float,
    isPlaying: Boolean,
    repeatRangeStartSeconds: Float?,
    repeatRangeEndSeconds: Float?,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isDragged by interactionSource.collectIsDraggedAsState()
    val isHeld = isPressed || isDragged
    val smoothPositionSeconds = animatePlaybackSeconds(
        targetSeconds = currentPositionSeconds,
        snap = isHeld || !isPlaying,
    )
    val trackHeight by animateDpAsState(if (isHeld) PRESSED_TRACK_HEIGHT else TRACK_HEIGHT, label = "trackHeight")
    val playedColor = JellyTubeTheme.colors.overlayContent
    val remainingColor = JellyTubeTheme.colors.overlayContentFaint
    val rangeColor = MaterialTheme.colorScheme.tertiary
    val total = playbackSeconds.coerceAtLeast(1L).toFloat()

    Slider(
        modifier = modifier.fillMaxWidth(),
        valueRange = 0f..playbackSeconds.toFloat(),
        value = smoothPositionSeconds.value,
        onValueChange = onValueChange,
        onValueChangeFinished = onValueChangeFinished,
        interactionSource = interactionSource,
        // 폭이 0 이라 트랙이 슬라이더 폭 전체를 쓴다. 높이는 잡을 자리를 남긴다.
        thumb = { Spacer(Modifier.size(0.dp, PRESSED_TRACK_HEIGHT)) },
        track = { sliderState ->
            Canvas(modifier = Modifier.fillMaxWidth().height(trackHeight)) {
                fun xOf(seconds: Float) = (seconds / total).coerceIn(0f, 1f) * size.width
                val positionX = xOf(sliderState.value)
                val startX = repeatRangeStartSeconds?.let(::xOf)
                val endX = repeatRangeEndSeconds?.let(::xOf)
                fun segment(from: Float, to: Float, color: Color) {
                    if (to > from) drawRect(color, Offset(from, 0f), Size(to - from, size.height))
                }
                // 칸마다 둥글리면 구간이 시작하는 자리에 홈이 팬다. 트랙 바깥만 둥글게 자른다.
                val outline = Path().apply { addRoundRect(RoundRect(size.toRect(), CornerRadius(size.height / 2))) }
                clipPath(outline) {
                    segment(0f, size.width, remainingColor)
                    segment(0f, positionX, playedColor)
                    if (startX != null && endX != null) {
                        segment(startX, endX, rangeColor.copy(alpha = REPEAT_RANGE_AHEAD_ALPHA))
                        segment(startX, minOf(endX, positionX), rangeColor)
                    }
                }
                listOfNotNull(startX, endX).forEach { drawRangeMark(it, rangeColor) }
            }
        },
    )
}

private fun DrawScope.drawRangeMark(x: Float, color: Color) {
    val half = RANGE_MARK_HEIGHT.toPx() / 2
    val centerY = size.height / 2
    drawLine(color, Offset(x, centerY - half), Offset(x, centerY + half), RANGE_MARK_WIDTH.toPx(), StrokeCap.Round)
}

@Preview
@Composable
private fun PlaybackSliderViewPreview() {
    JellyTubeTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(artworkBackdropFallback[1]),
        ) {
            PlaybackSliderView(
                playbackSeconds = 300,
                currentPositionSeconds = 90f,
                isPlaying = false,
                repeatRangeStartSeconds = 60f,
                repeatRangeEndSeconds = 240f,
                onValueChange = {},
                onValueChangeFinished = {},
            )
        }
    }
}

@Preview
@Composable
private fun PlaybackSliderViewWithoutRangePreview() {
    JellyTubeTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(artworkBackdropFallback[1]),
        ) {
            PlaybackSliderView(
                playbackSeconds = 300,
                currentPositionSeconds = 90f,
                isPlaying = false,
                repeatRangeStartSeconds = null,
                repeatRangeEndSeconds = null,
                onValueChange = {},
                onValueChangeFinished = {},
            )
        }
    }
}
