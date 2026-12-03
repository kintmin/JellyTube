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
import kotlin.math.roundToInt

/**
 * 바탕과 그림 레이어. 펜은 들어가지 않는다.
 *
 * **펜을 따로 굽는 이유는 지우개다.** 합쳐진 한 장에 구멍을 내면 그 자리에서 아래 그림까지
 * 뚫린다. 갈라 두면 지우는 동안 펜만 비워 보여 줄 수 있다.
 */
fun renderThumbnailImageBase(
    document: ThumbnailEditDocument,
    images: Map<String, ImageBitmap>,
): ImageBitmap = thumbnailBitmap(document) {
    drawRect(color = Color(document.backgroundArgb))
    document.imageLayers.forEach { layer ->
        drawImageLayer(layer = layer, image = images[layer.imageFileNameWithExt])
    }
}

/** 펜 획만 담은 투명한 한 장. 획이 없으면 null — 그만큼 비트맵을 들지 않는다. */
fun renderThumbnailPenLayer(document: ThumbnailEditDocument): ImageBitmap? {
    if (document.penStrokes.isEmpty()) return null
    // 비트맵 자체가 오프스크린이라 지우개가 여기서 바로 구멍을 낸다.
    return thumbnailBitmap(document) { document.penStrokes.forEach { drawThumbnailStroke(it) } }
}

/**
 * 저장되는 한 장.
 *
 * **화면이 그리는 두 장을 같은 순서로 합친다** — 그래서 보던 것과 다른 것이 저장되지 않는다.
 */
fun renderThumbnailDocument(
    document: ThumbnailEditDocument,
    images: Map<String, ImageBitmap>,
): ImageBitmap {
    val base = renderThumbnailImageBase(document = document, images = images)
    val pen = renderThumbnailPenLayer(document) ?: return base
    base.drawInto { drawImage(image = pen, topLeft = Offset.Zero) }
    return base
}

/** 밀도를 1 로 두어 문서 좌표가 곧 픽셀이 된다. */
private fun ImageBitmap.drawInto(block: DrawScope.() -> Unit) {
    CanvasDrawScope().draw(
        density = Density(density = 1f),
        layoutDirection = LayoutDirection.Ltr,
        canvas = Canvas(this),
        size = Size(width = width.toFloat(), height = height.toFloat()),
    ) { block() }
}

private fun thumbnailBitmap(
    document: ThumbnailEditDocument,
    block: DrawScope.() -> Unit,
): ImageBitmap = ImageBitmap(width = document.canvasWidthPx, height = document.canvasHeightPx)
    .also { it.drawInto(block) }

/**
 * 레이어 하나를 그린다. 그림 파일이 없으면 **그 레이어만 건너뛴다** — 기기를 옮겨 와 보조 파일이
 * 따라오지 않은 경우다.
 *
 * 투명도와 합성이 걸리면 레이어를 따로 합성해야 한다. 합성 방식은 레이어 전체가 아래와 섞이는
 * 것이라 그림 하나에 걸 수 없다.
 */
private fun DrawScope.drawImageLayer(layer: ThumbnailImageLayer, image: ImageBitmap?) {
    if (image == null) return

    val needsOwnLayer = layer.blend != ThumbnailLayerBlend.Normal || layer.opacity < 1f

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
    drawContext.canvas.restore()
}

private fun DrawScope.drawLayerImage(layer: ThumbnailImageLayer, image: ImageBitmap) {
    val dstWidth = layer.dstRect.width.roundToInt()
    val dstHeight = layer.dstRect.height.roundToInt()
    if (dstWidth <= 0 || dstHeight <= 0) return

    drawImage(
        image = image,
        dstOffset = IntOffset(x = layer.dstRect.left.roundToInt(), y = layer.dstRect.top.roundToInt()),
        dstSize = IntSize(width = dstWidth, height = dstHeight),
        // 합성과 투명도는 레이어를 합칠 때 걸린다. 여기서 또 걸면 두 번 적용된다.
        filterQuality = FilterQuality.Medium,
    )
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
