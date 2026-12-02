package com.kintmin.presentation.ui.thumbnail_edit.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditDocument

/**
 * 자르는 범위와 그 핸들. **핸들 근처에서 시작한 끌기만 가져간다** — 그 밖에서는 아무것도
 * 소비하지 않아 캔버스의 줌과 이동이 그대로 돈다.
 */
@Composable
fun BoxScope.ThumbnailCropOverlay(
    document: ThumbnailEditDocument,
    cropState: ThumbnailCropState,
    viewport: ThumbnailViewportState,
    onCropped: (ThumbnailCropState.CropBounds) -> Unit,
) {
    val density = LocalDensity.current
    val touchRadiusPx = with(density) { HANDLE_TOUCH_RADIUS_DP.dp.toPx() }
    val snapDistanceDocumentPx = with(density) { ThumbnailCropState.SNAP_ENTER_DP.dp.toPx() } / viewport.scale
    val currentOnCropped by rememberUpdatedState(onCropped)

    LaunchedEffect(document.canvasWidthPx, document.canvasHeightPx) {
        cropState.reset(IntSize(width = document.canvasWidthPx, height = document.canvasHeightPx))
    }

    val snapX = document.imageLayers.flatMap { listOf(it.dstRect.left, it.dstRect.right) }
    val snapY = document.imageLayers.flatMap { listOf(it.dstRect.top, it.dstRect.bottom) }

    val handleColor = MaterialTheme.colorScheme.primary
    val frameColor = MaterialTheme.colorScheme.onSurface

    Canvas(
        modifier = Modifier
            .matchParentSize()
            .pointerInput(cropState, viewport, snapDistanceDocumentPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val handle = cropState.rect
                        .toScreen(viewport)
                        .handleAt(position = down.position, radius = touchRadiusPx)
                        ?: return@awaitEachGesture

                    down.consume()
                    cropState.startDrag(handle)
                    drag(down.id) { change ->
                        cropState.drag(
                            // 화면에서 끈 거리를 문서 거리로 돌린다.
                            delta = change.positionChange() / viewport.scale,
                            snapX = snapX,
                            snapY = snapY,
                            snapDistancePx = snapDistanceDocumentPx,
                        )
                        change.consume()
                    }
                    cropState.endDrag()
                    currentOnCropped(cropState.toCropBounds())
                }
            },
    ) {
        val frame = cropState.rect.toScreen(viewport)
        drawCropFrame(frame = frame, frameColor = frameColor, handleColor = handleColor)
    }
}

private fun DrawScope.drawCropFrame(frame: Rect, frameColor: Color, handleColor: Color) {
    drawRect(
        color = frameColor,
        topLeft = frame.topLeft,
        size = frame.size,
        style = Stroke(width = 1.dp.toPx()),
    )
    // 삼등분 선. 어디를 자르는지 눈으로 가늠하게 한다.
    for (step in 1..2) {
        val x = frame.left + frame.width * step / 3f
        val y = frame.top + frame.height * step / 3f
        drawLine(
            color = frameColor.copy(alpha = 0.3f),
            start = Offset(x = x, y = frame.top),
            end = Offset(x = x, y = frame.bottom),
        )
        drawLine(
            color = frameColor.copy(alpha = 0.3f),
            start = Offset(x = frame.left, y = y),
            end = Offset(x = frame.right, y = y),
        )
    }

    val handleSize = HANDLE_SIZE_DP.dp.toPx()
    ThumbnailHandle.entries.forEach { handle ->
        val center = frame.handleCenter(handle)
        drawRect(
            color = handleColor,
            topLeft = Offset(x = center.x - handleSize / 2f, y = center.y - handleSize / 2f),
            size = Size(width = handleSize, height = handleSize),
        )
    }
}

private fun Rect.toScreen(viewport: ThumbnailViewportState) = Rect(
    left = viewport.offset.x + left * viewport.scale,
    top = viewport.offset.y + top * viewport.scale,
    right = viewport.offset.x + right * viewport.scale,
    bottom = viewport.offset.y + bottom * viewport.scale,
)

private fun Rect.handleCenter(handle: ThumbnailHandle): Offset {
    val centerX = left + width / 2f
    val centerY = top + height / 2f
    return when (handle) {
        ThumbnailHandle.Left -> Offset(x = left, y = centerY)
        ThumbnailHandle.Top -> Offset(x = centerX, y = top)
        ThumbnailHandle.Right -> Offset(x = right, y = centerY)
        ThumbnailHandle.Bottom -> Offset(x = centerX, y = bottom)
        ThumbnailHandle.TopLeft -> Offset(x = left, y = top)
        ThumbnailHandle.TopRight -> Offset(x = right, y = top)
        ThumbnailHandle.BottomLeft -> Offset(x = left, y = bottom)
        ThumbnailHandle.BottomRight -> Offset(x = right, y = bottom)
    }
}

/** 모서리를 변보다 먼저 본다 — 겹치는 자리에서 모서리를 집으려는 손이 더 흔하다. */
private fun Rect.handleAt(position: Offset, radius: Float): ThumbnailHandle? =
    CORNERS_FIRST.firstOrNull { handle ->
        (handleCenter(handle) - position).getDistance() <= radius
    }

private val CORNERS_FIRST = listOf(
    ThumbnailHandle.TopLeft,
    ThumbnailHandle.TopRight,
    ThumbnailHandle.BottomLeft,
    ThumbnailHandle.BottomRight,
    ThumbnailHandle.Left,
    ThumbnailHandle.Top,
    ThumbnailHandle.Right,
    ThumbnailHandle.Bottom,
)

private const val HANDLE_SIZE_DP = 12f

/** 48dp 터치 타깃의 절반. 핸들은 작게 보여도 잡기는 넉넉해야 한다. */
private const val HANDLE_TOUCH_RADIUS_DP = 24f
