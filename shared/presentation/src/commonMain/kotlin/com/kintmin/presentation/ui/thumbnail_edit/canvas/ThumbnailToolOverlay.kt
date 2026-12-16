package com.kintmin.presentation.ui.thumbnail_edit.canvas

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditDocument
import com.kintmin.domain.thumbnail_edit.model.ThumbnailPoint
import com.kintmin.domain.thumbnail_edit.model.ThumbnailRect
import com.kintmin.domain.thumbnail_edit.model.ThumbnailStroke
import com.kintmin.presentation.ui.thumbnail_edit.thumbnailCursorCore
import com.kintmin.presentation.ui.thumbnail_edit.thumbnailCursorEdge
import com.kintmin.presentation.ui.thumbnail_edit.tool.ThumbnailEraserStyle
import com.kintmin.presentation.ui.thumbnail_edit.tool.ThumbnailPenStyle
import com.kintmin.presentation.ui.thumbnail_edit.tool.ThumbnailTool

/** 고른 도구에 맞는 덧그림을 캔버스 위에 올린다. */
@Composable
fun BoxScope.ThumbnailToolOverlay(
    tool: ThumbnailTool?,
    document: ThumbnailEditDocument,
    viewport: ThumbnailViewportState,
    cropState: ThumbnailCropState,
    drawingState: ThumbnailDrawingState,
    layerTransformState: ThumbnailLayerTransformState,
    selectedLayerIndex: Int?,
    penStyle: ThumbnailPenStyle,
    eraserStyle: ThumbnailEraserStyle,
    isPickingColor: Boolean,
    isStylusOnly: Boolean,
    eyedropperState: ThumbnailEyedropperState,
    pixelSource: ThumbnailPixelSource,
    minTopPx: Float,
    onColorPicked: (Int) -> Unit,
    onCropped: (ThumbnailCropState.CropBounds) -> Unit,
    onPenStrokeDrawn: (List<ThumbnailPoint>) -> Unit,
    onEraseStrokeDrawn: (List<ThumbnailPoint>) -> Unit,
    onStrokeBlocked: () -> Unit,
    onSelectLayer: (Int?) -> Unit,
    onLayerTransformed: (index: Int, dstRect: ThumbnailRect) -> Unit,
) {
    // 색을 집는 동안에는 도구가 손가락을 받지 않는다. 그리려던 것이 아니라 집으려던 것이다.
    if (isPickingColor) {
        ThumbnailEyedropperOverlay(
            state = eyedropperState,
            viewport = viewport,
            pixelSource = pixelSource,
            minTopPx = minTopPx,
            onPicked = onColorPicked,
        )
        return
    }

    val outlineWidthPx = with(LocalDensity.current) { ERASE_CURSOR_OUTLINE_DP.dp.toPx() }
    val erasePreview: DrawScope.(List<ThumbnailPoint>) -> Unit = { points ->
        drawErasePreview(
            points = points,
            widthPx = eraserStyle.widthPx,
            coreColor = thumbnailCursorCore,
            edgeColor = thumbnailCursorEdge,
            // 문서 좌표계로 그리므로 배율로 나눠야 화면에서 굵기가 일정하다.
            outlineWidthPx = outlineWidthPx / viewport.scale,
        )
    }

    when (tool) {
        ThumbnailTool.Crop -> ThumbnailCropOverlay(
            document = document,
            cropState = cropState,
            viewport = viewport,
            onCropped = onCropped,
        )

        ThumbnailTool.Pen -> ThumbnailStrokeOverlay(
            drawingState = drawingState,
            viewport = viewport,
            canDraw = document.canAddStroke,
            isStylusOnly = isStylusOnly,
            onBlocked = onStrokeBlocked,
            onStrokeDrawn = { if (drawingState.isErasing) onEraseStrokeDrawn(it) else onPenStrokeDrawn(it) },
        ) { points ->
            if (drawingState.isErasing) {
                erasePreview(points)
            } else {
                drawThumbnailStroke(
                    ThumbnailStroke.Pen(
                        points = points,
                        widthPx = penStyle.widthPx,
                        colorArgb = penStyle.colorArgb,
                        opacity = penStyle.opacity,
                    )
                )
            }
        }

        ThumbnailTool.Erase -> ThumbnailStrokeOverlay(
            drawingState = drawingState,
            viewport = viewport,
            canDraw = document.canAddStroke,
            isStylusOnly = isStylusOnly,
            onBlocked = onStrokeBlocked,
            onStrokeDrawn = onEraseStrokeDrawn,
            preview = erasePreview,
        )

        ThumbnailTool.Layer -> ThumbnailLayerOverlay(
            document = document,
            selectedLayerIndex = selectedLayerIndex,
            transformState = layerTransformState,
            viewport = viewport,
            onSelectLayer = onSelectLayer,
            onTransformed = onLayerTransformed,
        )

        null -> Unit
    }
}

/** 두 겹 중 안쪽 선의 굵기. 바깥은 그 두 배로 감싼다. */
private const val ERASE_CURSOR_OUTLINE_DP = 2f
