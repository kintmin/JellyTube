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
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import com.kintmin.domain.thumbnail_edit.model.ThumbnailPoint
import com.kintmin.presentation.platform.device.isStylusButtonPressed

/**
 * 손가락이나 펜이 지나간 자리를 모은다. 긋는 동안에는 [preview] 로만 보이고, 손을 뗄 때 한 번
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
    // 키로 걸지 않는다. 첫 펜 획이 펜 전용을 켜고, 문서는 획 사이에 상한에 닿는다 — 바뀔 때마다
    // 입력을 다시 시작하면 긋던 획과 얹어 둔 손바닥의 제스처가 끊긴다.
    val currentCanDraw by rememberUpdatedState(canDraw)
    val currentIsStylusOnly by rememberUpdatedState(isStylusOnly)

    Canvas(
        modifier = Modifier
            .matchParentSize()
            .pointerInput(drawingState, viewport) {
                awaitEachGesture {
                    drawStrokes(
                        drawingState = drawingState,
                        viewport = viewport,
                        canDraw = { currentCanDraw },
                        isStylusOnly = { currentIsStylusOnly },
                        onBlocked = { currentOnBlocked() },
                        onStrokeDrawn = { currentOnStrokeDrawn(it) },
                    )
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

/**
 * 한 제스처 동안 긋는다. 펜 전용이면 손이 남아 있는 동안 다음 펜 획도 여기서 받는다 — 제스처가
 * 끝나야 다음 제스처가 시작되므로, 그러지 않으면 얹어 둔 손바닥을 뗄 때까지 펜이 먹히지 않는다.
 */
internal suspend fun AwaitPointerEventScope.drawStrokes(
    drawingState: ThumbnailDrawingState,
    viewport: ThumbnailViewportState,
    canDraw: () -> Boolean,
    isStylusOnly: () -> Boolean,
    onBlocked: () -> Unit,
    onStrokeDrawn: (List<ThumbnailPoint>) -> Unit,
) {
    val firstDown = awaitFirstDown(requireUnconsumed = false)
    var down = if (isStylusOnly() && !firstDown.isStylus) awaitStylusDown() else firstDown

    while (down != null) {
        if (!canDraw()) {
            onBlocked()
            return
        }
        when (
            val end = drawStroke(
                down = down,
                drawingState = drawingState,
                viewport = viewport,
                isStylusOnly = isStylusOnly,
                onStrokeDrawn = onStrokeDrawn,
            )
        ) {
            StrokeEnd.Cancelled -> return
            is StrokeEnd.HandedToStylus -> down = end.stylus
            StrokeEnd.Drawn -> {
                if (!isStylusOnly() || currentEvent.isAllUp) return
                down = awaitStylusDown()
            }
        }
    }
}

private sealed interface StrokeEnd {
    data object Drawn : StrokeEnd
    data object Cancelled : StrokeEnd

    /** 손가락 획 도중 펜이 내려왔다. 그 손가락은 펜을 쥔 손바닥이다. */
    class HandedToStylus(val stylus: PointerInputChange) : StrokeEnd
}

/** [down] 이 떨어질 때까지 긋는다. */
private suspend fun AwaitPointerEventScope.drawStroke(
    down: PointerInputChange,
    drawingState: ThumbnailDrawingState,
    viewport: ThumbnailViewportState,
    isStylusOnly: () -> Boolean,
    onStrokeDrawn: (List<ThumbnailPoint>) -> Unit,
): StrokeEnd {
    down.consume()
    drawingState.start(
        documentPosition = viewport.toDocument(down.position),
        // 지우개 끝으로 대거나 펜 옆 버튼을 누른 채 대면 그 획만 지운다. 도구는 그대로다.
        isErasing = down.type == PointerType.Eraser || (down.isStylus && currentEvent.isStylusButtonPressed),
    )

    while (true) {
        val event = awaitPointerEvent()
        // 펜 전용은 펜이 처음 닿은 뒤에야 켜진다. 그 전에 얹은 손바닥이 긋기 시작했어도 펜에 넘긴다.
        if (!down.isStylus) {
            val stylus = event.changes.firstOrNull { it.isStylus && it.changedToDownIgnoreConsumed() }
            if (stylus != null) {
                drawingState.cancel()
                return StrokeEnd.HandedToStylus(stylus)
            }
        }
        // 두 번째 손가락이 내려오면 캔버스를 다루려는 것이다. 긋던 것은 버린다.
        // 펜으로 긋는 중이거나 펜 전용이면 다른 손은 펜을 쥔 손바닥이다.
        if (!down.isStylus && !isStylusOnly() && event.changes.count { it.pressed } > 1) {
            drawingState.cancel()
            return StrokeEnd.Cancelled
        }

        val change = event.changes.firstOrNull { it.id == down.id } ?: break
        if (!change.pressed) break

        // 빠르게 그으면 이벤트 사이가 벌어진다. 중간 자취를 함께 담아야 선이 각지지 않는다.
        change.historical.forEach { drawingState.add(viewport.toDocument(it.position)) }
        drawingState.add(viewport.toDocument(change.position))
        change.consume()
    }

    val points = drawingState.take()
    if (points.isNotEmpty()) onStrokeDrawn(points)
    return StrokeEnd.Drawn
}

/** 펜이 내려올 때까지 기다린다. 펜 없이 모든 손가락이 떨어지면 null 이다. */
private suspend fun AwaitPointerEventScope.awaitStylusDown(): PointerInputChange? {
    while (true) {
        val event = awaitPointerEvent()
        event.changes.firstOrNull { it.isStylus && it.changedToDownIgnoreConsumed() }?.let { return it }
        if (event.isAllUp) return null
    }
}
