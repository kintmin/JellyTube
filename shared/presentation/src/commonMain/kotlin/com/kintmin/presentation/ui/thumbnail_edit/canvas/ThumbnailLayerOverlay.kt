package com.kintmin.presentation.ui.thumbnail_edit.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditDocument
import com.kintmin.domain.thumbnail_edit.model.ThumbnailImageLayer
import com.kintmin.domain.thumbnail_edit.model.ThumbnailRect

/**
 * 고른 그림 레이어를 옮기고 크기를 바꾼다. 다른 그림을 누르면 그쪽이 골라지고 그대로 끌 수 있다.
 *
 * 그림이 없는 자리에서는 아무것도 소비하지 않아, 캔버스의 줌과 이동이 돈다.
 */
@Composable
fun BoxScope.ThumbnailLayerOverlay(
    document: ThumbnailEditDocument,
    selectedLayerIndex: Int?,
    transformState: ThumbnailLayerTransformState,
    viewport: ThumbnailViewportState,
    onSelectLayer: (Int?) -> Unit,
    onTransformed: (index: Int, dstRect: ThumbnailRect) -> Unit,
) {
    val density = LocalDensity.current
    val touchRadiusPx = with(density) { HANDLE_TOUCH_RADIUS_DP.dp.toPx() }
    val snapDistancePx = with(density) { ThumbnailCropState.SNAP_ENTER_DP.dp.toPx() } / viewport.scale

    val selected = selectedLayerIndex?.let { document.imageLayers.getOrNull(it) }
    val currentOnSelectLayer by rememberUpdatedState(onSelectLayer)
    val currentOnTransformed by rememberUpdatedState(onTransformed)

    if (selected != null) transformState.sync(selected.dstRect)

    val frameColor = MaterialTheme.colorScheme.tertiary

    Canvas(
        modifier = Modifier
            .matchParentSize()
            .pointerInput(document, selectedLayerIndex, viewport, snapDistancePx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val documentPosition = viewport.toDocument(down.position)

                    val pick = pickThumbnailLayer(
                        selectedIndex = selectedLayerIndex,
                        handleUnderTouch = selected?.let {
                            transformState.rect.toScreen(viewport)
                                .handleAt(down.position, touchRadiusPx, it.rotationDeg)
                        },
                        topmostIndexAtPoint = document.imageLayerIndexAt(documentPosition),
                        isInsideSelected = selected != null &&
                            transformState.rect.containsRotated(documentPosition, selected.rotationDeg),
                    )
                    if (pick is ThumbnailLayerPick.None) return@awaitEachGesture

                    down.consume()

                    // 집은 그림이 바뀌면 그 자리에서부터 끈다 — 고르려고 한 번 더 누르지 않는다.
                    val index = when (pick) {
                        is ThumbnailLayerPick.Select -> {
                            currentOnSelectLayer(pick.index)
                            transformState.sync(document.imageLayers[pick.index].dstRect)
                            pick.index
                        }

                        else -> selectedLayerIndex ?: return@awaitEachGesture
                    }

                    // 문턱을 넘기 전에는 끌지 않는다. 고르려고 누른 손이 조금 밀리면 자석이 그 몇
                    // 배를 옮겨 버린다.
                    awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
                        ?: return@awaitEachGesture

                    // 변은 그림의 축을 따라 움직이므로 끈 거리도 그 축으로 돌려 놓는다.
                    val resizeRotationDeg = if (pick is ThumbnailLayerPick.Resize) selected?.rotationDeg ?: 0f else 0f
                    when (pick) {
                        is ThumbnailLayerPick.Resize -> transformState.startResize(pick.handle, resizeRotationDeg)
                        else -> transformState.startMove()
                    }

                    val others = document.imageLayers.filterIndexed { layerIndex, _ -> layerIndex != index }
                    drag(down.id) { change ->
                        val targets = document.snapTargets(
                            others = others,
                            movingSize = transformState.rect.size,
                            isMoving = transformState.isMoving,
                        )
                        transformState.drag(
                            delta = change.positionChange().rotatedAround(Offset.Zero, -resizeRotationDeg) / viewport.scale,
                            snapLeft = targets.left,
                            snapTop = targets.top,
                            snapRight = targets.right,
                            snapBottom = targets.bottom,
                            snapDistancePx = snapDistancePx,
                        )
                        change.consume()
                    }

                    transformState.end()
                    currentOnTransformed(index, transformState.toThumbnailRect())
                }
            },
    ) {
        if (selected == null) return@Canvas

        val frame = transformState.rect.toScreen(viewport)
        rotate(degrees = selected.rotationDeg, pivot = frame.center) {
            drawRect(
                color = frameColor,
                topLeft = frame.topLeft,
                size = frame.size,
                style = Stroke(width = 1.dp.toPx()),
            )
            val handleSize = HANDLE_SIZE_DP.dp.toPx()
            ThumbnailHandle.entries.forEach { handle ->
                val center = frame.handleCenter(handle)
                drawRect(
                    color = frameColor,
                    topLeft = Offset(x = center.x - handleSize / 2f, y = center.y - handleSize / 2f),
                    size = Size(width = handleSize, height = handleSize),
                )
            }
        }
    }
}

private class SnapTargets(
    val left: List<Float>,
    val top: List<Float>,
    val right: List<Float>,
    val bottom: List<Float>,
)

/**
 * 붙을 자리.
 *
 * 옮길 때는 **왼쪽 위 모서리 하나만** 붙이면 되므로, 가운데 맞춤과 오른쪽 맞춤도 그 모서리가
 * 가질 값으로 바꿔 둔다. 크기를 바꿀 때는 끄는 변이 그대로 붙는다.
 */
private fun ThumbnailEditDocument.snapTargets(
    others: List<ThumbnailImageLayer>,
    movingSize: Size,
    isMoving: Boolean,
): SnapTargets {
    val canvasWidth = canvasWidthPx.toFloat()
    val canvasHeight = canvasHeightPx.toFloat()
    val verticalEdges = listOf(0f, canvasWidth) + others.flatMap { listOf(it.dstRect.left, it.dstRect.right) }
    val horizontalEdges = listOf(0f, canvasHeight) + others.flatMap { listOf(it.dstRect.top, it.dstRect.bottom) }

    if (!isMoving) {
        return SnapTargets(
            left = verticalEdges,
            top = horizontalEdges,
            right = verticalEdges,
            bottom = horizontalEdges,
        )
    }

    return SnapTargets(
        left = verticalEdges + verticalEdges.map { it - movingSize.width } + (canvasWidth - movingSize.width) / 2f,
        top = horizontalEdges + horizontalEdges.map { it - movingSize.height } + (canvasHeight - movingSize.height) / 2f,
        right = emptyList(),
        bottom = emptyList(),
    )
}

/** 그 자리에 있는 가장 위 그림. 위에 있는 것부터 본다. */
private fun ThumbnailEditDocument.imageLayerIndexAt(documentPosition: Offset): Int? =
    imageLayers.indices.reversed().firstOrNull { index ->
        val layer = imageLayers[index]
        layer.dstRect.toComposeRect().containsRotated(documentPosition, layer.rotationDeg)
    }

private fun ThumbnailRect.toComposeRect() = Rect(left = left, top = top, right = right, bottom = bottom)

private const val HANDLE_SIZE_DP = 12f
