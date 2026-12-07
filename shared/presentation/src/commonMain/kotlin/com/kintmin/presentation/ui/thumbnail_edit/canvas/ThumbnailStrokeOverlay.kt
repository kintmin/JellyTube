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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import com.kintmin.domain.thumbnail_edit.model.ThumbnailPoint

/**
 * 손가락이 지나간 자리를 모은다. 긋는 동안에는 [preview] 로만 보이고, 손을 뗄 때 한 번
 * [onStrokeDrawn] 으로 넘어간다 — 점 하나마다 문서를 바꾸면 그때마다 캔버스를 다시 굽게 된다.
 *
 * [preview] 는 **문서 좌표계**에서 그린다. 보고 있는 자리로 옮기는 일은 여기서 한다.
 */
@Composable
fun BoxScope.ThumbnailStrokeOverlay(
    drawingState: ThumbnailDrawingState,
    viewport: ThumbnailViewportState,
    /** 문서가 더 담을 수 있는지. 담을 수 없으면 긋게 두지 않는다 — 그어 놓고 버리는 것보다 낫다. */
    canDraw: Boolean,
    /** 펜으로만 긋는다. 손가락은 캔버스가 받는다 — 펜을 쥔 손바닥이 닿아도 선이 남지 않는다. */
    isStylusOnly: Boolean,
    onBlocked: () -> Unit,
    onStrokeDrawn: (List<ThumbnailPoint>) -> Unit,
    preview: DrawScope.(points: List<ThumbnailPoint>) -> Unit,
) {
    val currentOnStrokeDrawn by rememberUpdatedState(onStrokeDrawn)
    val currentOnBlocked by rememberUpdatedState(onBlocked)

    Canvas(
        modifier = Modifier
            .matchParentSize()
            .pointerInput(drawingState, viewport, canDraw, isStylusOnly) {
                awaitEachGesture {
                    val firstDown = awaitFirstDown(requireUnconsumed = false)
                    // 손바닥을 먼저 얹고 펜을 대는 일이 흔하다. 손가락에서 끝내면 그 손을 뗄 때까지
                    // 다음 제스처가 시작되지 않아 펜이 먹히지 않는다.
                    val down = if (isStylusOnly && !firstDown.isStylus) {
                        awaitStylusDown() ?: return@awaitEachGesture
                    } else {
                        firstDown
                    }
                    if (!canDraw) {
                        currentOnBlocked()
                        return@awaitEachGesture
                    }
                    down.consume()
                    drawingState.start(viewport.toDocument(down.position))

                    while (true) {
                        val event = awaitPointerEvent()
                        // 두 번째 손가락이 내려오면 캔버스를 다루려는 것이다. 긋던 것은 버린다.
                        // 펜 전용이면 손가락은 긋는 것과 상관없다.
                        if (!isStylusOnly && event.changes.count { it.pressed } > 1) {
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
        val pending = drawingState.pendingPoints
        val live = drawingState.livePoints
        if (pending.isEmpty() && live.isEmpty()) return@Canvas

        withTransform({
            translate(left = viewport.offset.x, top = viewport.offset.y)
            scale(scaleX = viewport.scale, scaleY = viewport.scale, pivot = Offset.Zero)
        }) {
            // 두 획을 한 줄로 이어 그리면 사이에 없던 선이 생긴다. 따로 그린다.
            if (pending.isNotEmpty()) preview(pending)
            if (live.isNotEmpty()) preview(live)
        }
    }
}

/** 펜이 내려올 때까지 기다린다. 펜 없이 모든 손가락이 떨어지면 null 이다. */
private suspend fun AwaitPointerEventScope.awaitStylusDown(): PointerInputChange? {
    while (true) {
        val event = awaitPointerEvent()
        event.changes.firstOrNull { it.isStylus && it.changedToDownIgnoreConsumed() }?.let { return it }
        if (event.changes.none { it.pressed }) return null
    }
}
