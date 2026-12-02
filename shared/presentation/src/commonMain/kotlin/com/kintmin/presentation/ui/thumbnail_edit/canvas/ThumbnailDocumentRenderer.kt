package com.kintmin.presentation.ui.thumbnail_edit.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditDocument
import com.kintmin.domain.thumbnail_edit.model.ThumbnailImageLayer
import com.kintmin.domain.thumbnail_edit.model.ThumbnailLayerBlend
import com.kintmin.domain.thumbnail_edit.model.ThumbnailStroke
import kotlin.math.roundToInt

/**
 * 문서를 비트맵 한 장으로 굽는다.
 *
 * **화면이 그리는 것과 저장되는 것이 이 함수 하나를 거친다.** 그래서 보던 것과 다른 것이
 * 저장되지 않는다. 밀도를 1 로 두어 문서 좌표가 곧 픽셀이 된다.
 */
fun renderThumbnailDocument(
    document: ThumbnailEditDocument,
    images: Map<String, ImageBitmap>,
): ImageBitmap {
    val bitmap = ImageBitmap(width = document.canvasWidthPx, height = document.canvasHeightPx)
    CanvasDrawScope().draw(
        density = Density(density = 1f),
        layoutDirection = LayoutDirection.Ltr,
        canvas = Canvas(bitmap),
        size = Size(width = document.canvasWidthPx.toFloat(), height = document.canvasHeightPx.toFloat()),
    ) {
        drawThumbnailDocument(document = document, images = images)
    }
    return bitmap
}

/** 바탕 → 그림 레이어(아래에서 위로) → 펜 순서로 그린다. */
fun DrawScope.drawThumbnailDocument(
    document: ThumbnailEditDocument,
    images: Map<String, ImageBitmap>,
) {
    drawRect(color = Color(document.backgroundArgb))
    document.imageLayers.forEach { layer ->
        drawImageLayer(layer = layer, image = images[layer.imageFileNameWithExt])
    }
    drawPenStrokes(document.penStrokes)
}

/**
 * 레이어 하나를 그린다. 그림 파일이 없으면 **그 레이어만 건너뛴다** — 기기를 옮겨 와 보조 파일이
 * 따라오지 않은 경우다.
 *
 * 투명도·합성·지우개가 걸리면 레이어를 따로 합성해야 한다. 합성 방식은 레이어 전체가 아래와
 * 섞이는 것이라 그림 하나에 걸 수 없고, 지우개는 오프스크린 안에서만 구멍을 낸다.
 */
private fun DrawScope.drawImageLayer(layer: ThumbnailImageLayer, image: ImageBitmap?) {
    if (image == null) return

    val needsOwnLayer = layer.erases.isNotEmpty() ||
        layer.blend != ThumbnailLayerBlend.Normal ||
        layer.opacity < 1f

    if (!needsOwnLayer) {
        rotate(degrees = layer.rotationDeg, pivot = layer.pivot()) { drawLayerImage(layer, image) }
        return
    }

    drawContext.canvas.saveLayer(
        bounds = Rect(offset = Offset.Zero, size = size),
        paint = Paint().apply {
            blendMode = layer.blend.toBlendMode()
            alpha = layer.opacity
        },
    )
    rotate(degrees = layer.rotationDeg, pivot = layer.pivot()) { drawLayerImage(layer, image) }
    // 지우개 좌표는 캔버스 기준이다 — 사용자가 화면에서 본 자리를 지우므로 회전 변환 밖에서 그린다.
    layer.erases.forEach { drawThumbnailStroke(it) }
    drawContext.canvas.restore()
}

private fun DrawScope.drawLayerImage(layer: ThumbnailImageLayer, image: ImageBitmap) {
    val dstWidth = layer.dstRect.width.roundToInt()
    val dstHeight = layer.dstRect.height.roundToInt()
    if (dstWidth <= 0 || dstHeight <= 0) return

    val srcLeft = (layer.srcCrop.left * image.width).roundToInt().coerceIn(0, image.width - 1)
    val srcTop = (layer.srcCrop.top * image.height).roundToInt().coerceIn(0, image.height - 1)
    val srcWidth = ((layer.srcCrop.width * image.width).roundToInt()).coerceIn(1, image.width - srcLeft)
    val srcHeight = ((layer.srcCrop.height * image.height).roundToInt()).coerceIn(1, image.height - srcTop)

    drawImage(
        image = image,
        srcOffset = IntOffset(x = srcLeft, y = srcTop),
        srcSize = IntSize(width = srcWidth, height = srcHeight),
        dstOffset = IntOffset(x = layer.dstRect.left.roundToInt(), y = layer.dstRect.top.roundToInt()),
        dstSize = IntSize(width = dstWidth, height = dstHeight),
        // 합성과 투명도는 레이어를 합칠 때 걸린다. 여기서 또 걸면 두 번 적용된다.
        filterQuality = FilterQuality.Medium,
    )
}

/** 지우개가 섞여 있으면 펜 레이어도 따로 합성해야 한다. */
private fun DrawScope.drawPenStrokes(strokes: List<ThumbnailStroke>) {
    if (strokes.isEmpty()) return

    if (strokes.none { it is ThumbnailStroke.Erase }) {
        strokes.forEach { drawThumbnailStroke(it) }
        return
    }

    drawContext.canvas.saveLayer(bounds = Rect(offset = Offset.Zero, size = size), paint = Paint())
    strokes.forEach { drawThumbnailStroke(it) }
    drawContext.canvas.restore()
}

private fun ThumbnailImageLayer.pivot() = Offset(
    x = dstRect.left + dstRect.width / 2f,
    y = dstRect.top + dstRect.height / 2f,
)

private fun ThumbnailLayerBlend.toBlendMode(): BlendMode = when (this) {
    ThumbnailLayerBlend.Normal -> BlendMode.SrcOver
    ThumbnailLayerBlend.Overlay -> BlendMode.Overlay
    ThumbnailLayerBlend.Add -> BlendMode.Plus
    ThumbnailLayerBlend.Difference -> BlendMode.Difference
}
