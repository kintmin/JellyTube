package com.kintmin.presentation.ui.thumbnail_edit.canvas

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditDocument
import com.kintmin.domain.thumbnail_edit.model.ThumbnailPoint
import com.kintmin.domain.thumbnail_edit.model.ThumbnailRect
import com.kintmin.domain.thumbnail_edit.model.ThumbnailStroke
import com.kintmin.presentation.ui.thumbnail_edit.tool.ThumbnailEraserStyle
import com.kintmin.presentation.ui.thumbnail_edit.tool.ThumbnailLayerTarget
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
    layerTarget: ThumbnailLayerTarget,
    penStyle: ThumbnailPenStyle,
    eraserStyle: ThumbnailEraserStyle,
    onCropped: (ThumbnailCropState.CropBounds) -> Unit,
    onPenStrokeDrawn: (List<ThumbnailPoint>) -> Unit,
    onEraseStrokeDrawn: (List<ThumbnailPoint>) -> Unit,
    onStrokeBlocked: () -> Unit,
    onSelectLayer: (ThumbnailLayerTarget) -> Unit,
    onLayerTransformed: (index: Int, dstRect: ThumbnailRect) -> Unit,
) {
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
            onBlocked = onStrokeBlocked,
            onStrokeDrawn = onPenStrokeDrawn,
        ) { points ->
            drawThumbnailStroke(
                ThumbnailStroke.Pen(
                    points = points,
                    widthPx = penStyle.widthPx,
                    colorArgb = penStyle.colorArgb,
                    opacity = penStyle.opacity,
                )
            )
        }

        ThumbnailTool.Erase -> {
            val cursorColor = MaterialTheme.colorScheme.onSurface
            ThumbnailStrokeOverlay(
                drawingState = drawingState,
                viewport = viewport,
                canDraw = document.canAddStroke,
                onBlocked = onStrokeBlocked,
                onStrokeDrawn = onEraseStrokeDrawn,
            ) { points ->
                drawErasePreview(
                    points = points,
                    widthPx = eraserStyle.widthPx,
                    color = cursorColor,
                    // 문서 좌표계로 그리므로 배율로 나눠야 화면에서 굵기가 일정하다.
                    outlineWidthPx = 1f / viewport.scale,
                )
            }
        }

        ThumbnailTool.Layer -> ThumbnailLayerOverlay(
            document = document,
            layerTarget = layerTarget,
            transformState = layerTransformState,
            viewport = viewport,
            onSelectLayer = onSelectLayer,
            onTransformed = onLayerTransformed,
        )

        null -> Unit
    }
}
