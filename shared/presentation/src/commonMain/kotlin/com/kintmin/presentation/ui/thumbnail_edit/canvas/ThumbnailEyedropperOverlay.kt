package com.kintmin.presentation.ui.thumbnail_edit.canvas

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * 스포이드. 닿은 자리의 색을 돋보기로 미리 보여 주고, **손을 뗄 때** 집는다.
 *
 * 두 번째 손가락이 닿으면 이번 시도를 버린다 — 캔버스를 다루려는 것이다. 캔버스 밖에서 떼도 같다.
 * 어느 쪽이든 스포이드는 풀리지 않아 다시 시도할 수 있다.
 */
@Composable
fun BoxScope.ThumbnailEyedropperOverlay(
    state: ThumbnailEyedropperState,
    viewport: ThumbnailViewportState,
    pixelSource: ThumbnailPixelSource,
    /** 조작부가 차지한 위쪽 높이. 돋보기가 그 밑으로만 뜬다. */
    minTopPx: Float,
    onPicked: (Int) -> Unit,
) {
    val currentOnPicked by rememberUpdatedState(onPicked)
    var overlaySize by remember { mutableStateOf(Size.Zero) }
    val density = LocalDensity.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { overlaySize = Size(it.width.toFloat(), it.height.toFloat()) }
            .pointerInput(state, viewport, pixelSource) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    var position = down.position
                    state.moveTo(position, viewport, pixelSource)

                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.changes.count { it.pressed } > 1) {
                            state.clear()
                            return@awaitEachGesture
                        }

                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break

                        position = change.position
                        state.moveTo(position, viewport, pixelSource)
                        change.consume()
                    }

                    // 떼는 순간의 위치는 손가락이 뜨며 튈 수 있다. 마지막으로 움직인 자리의 색을 쓴다.
                    val picked = state.colorArgb
                    state.clear()
                    if (picked != null) currentOnPicked(picked)
                }
            },
    ) {
        val finger = state.finger
        if (finger != null && overlaySize != Size.Zero) {
            val loupeSizePx = with(density) { THUMBNAIL_LOUPE_SIZE_DP.dp.toPx() }
            val topLeft = loupeTopLeft(
                finger = finger,
                loupeSizePx = loupeSizePx,
                gapPx = with(density) { LOUPE_GAP_DP.dp.toPx() },
                container = overlaySize,
                marginPx = with(density) { LOUPE_MARGIN_DP.dp.toPx() },
                minTopPx = minTopPx,
            )
            Box(modifier = Modifier.offset { IntOffset(topLeft.x.roundToInt(), topLeft.y.roundToInt()) }) {
                ThumbnailLoupe(state = state, pixelSource = pixelSource)
            }
        }
    }
}

private fun ThumbnailEyedropperState.moveTo(
    position: Offset,
    viewport: ThumbnailViewportState,
    pixelSource: ThumbnailPixelSource,
) {
    val base = pixelSource.base
    val pixel = base?.let {
        thumbnailPixelAt(
            documentPosition = viewport.toDocument(position),
            widthPx = it.width,
            heightPx = it.height,
        )
    }
    move(finger = position, pixel = pixel, colorArgb = pixel?.let(pixelSource::colorAt))
}

private const val LOUPE_GAP_DP = 40
private const val LOUPE_MARGIN_DP = 8
