package com.kintmin.presentation.ui.thumbnail_edit.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import com.kintmin.domain.thumbnail_edit.model.ThumbnailPoint
import com.kintmin.domain.thumbnail_edit.model.ThumbnailStroke
import com.kintmin.presentation.ui.thumbnail_edit.tool.ThumbnailPenStyle

/**
 * 손가락이 지나간 자리를 받아 그린다. 긋는 동안에는 **여기서만** 그려지고, 손을 뗄 때 한 번
 * 문서로 넘어간다 — 점 하나마다 문서를 바꾸면 그때마다 캔버스를 다시 굽게 된다.
 */
@Composable
fun BoxScope.ThumbnailDrawOverlay(
    drawingState: ThumbnailDrawingState,
    viewport: ThumbnailViewportState,
    penStyle: ThumbnailPenStyle,
    onStrokeDrawn: (List<ThumbnailPoint>) -> Unit,
) {
    val currentOnStrokeDrawn by rememberUpdatedState(onStrokeDrawn)

    Canvas(
        modifier = Modifier
            .matchParentSize()
            .pointerInput(drawingState, viewport) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    drawingState.start(viewport.toDocument(down.position))

                    while (true) {
                        val event = awaitPointerEvent()
                        // 두 번째 손가락이 내려오면 캔버스를 다루려는 것이다. 긋던 것은 버린다.
                        if (event.changes.count { it.pressed } > 1) {
                            drawingState.cancel()
                            return@awaitEachGesture
                        }

                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break

                        // 빠르게 그으면 이벤트 사이가 벌어진다. 중간 자취를 함께 담아야 선이 각지지 않는다.
                        change.historical.forEach { drawingState.add(viewport.toDocument(it.position)) }
                        drawingState.add(viewport.toDocument(change.position))
                        change.consume()
                    }

                    val points = drawingState.take()
                    if (points.isNotEmpty()) currentOnStrokeDrawn(points)
                }
            },
    ) {
        if (!drawingState.isDrawing) return@Canvas

        val stroke = ThumbnailStroke.Pen(
            points = drawingState.points,
            widthPx = penStyle.widthPx,
            colorArgb = penStyle.colorArgb,
            opacity = penStyle.opacity,
        )
        // 문서 좌표로 그린 뒤 보고 있는 자리로 옮긴다. 저장될 때와 같은 좌표계다.
        withTransform({
            translate(left = viewport.offset.x, top = viewport.offset.y)
            scale(scaleX = viewport.scale, scaleY = viewport.scale, pivot = Offset.Zero)
        }) {
            drawThumbnailStroke(stroke)
        }
    }
}
