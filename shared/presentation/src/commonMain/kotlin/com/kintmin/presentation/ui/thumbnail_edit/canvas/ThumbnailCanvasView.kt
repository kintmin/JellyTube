package com.kintmin.presentation.ui.thumbnail_edit.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditDocument
import com.kintmin.domain.thumbnail_edit.model.ThumbnailStroke
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 편집 캔버스. 문서를 비트맵으로 구워 두고 그것만 그린다 — 획이 늘어도 프레임마다 다시 그리지
 * 않는다. 저장할 때와 **같은 함수**로 굽기 때문에 보이는 것이 곧 저장되는 것이다.
 *
 * 줌과 이동은 두 장을 함께 담은 [androidx.compose.ui.graphics.graphicsLayer] 의 속성만 바꾼다.
 * 람다 안에서 값을 읽으므로 제스처가 recomposition 을 일으키지 않는다.
 */
@Composable
fun ThumbnailCanvasView(
    document: ThumbnailEditDocument,
    images: Map<String, ImageBitmap>,
    modifier: Modifier = Modifier,
    viewport: ThumbnailViewportState = rememberThumbnailViewportState(),
    /** 구워진 그림을 스포이드가 읽을 수 있게 내보낸다. */
    pixelSource: ThumbnailPixelSource = remember { ThumbnailPixelSource() },
    /** 한 손가락으로도 밀 수 있는지. 한 손가락이 할 일이 없을 때만 켠다. */
    allowOneFingerPan: Boolean = false,
    /** 펜이 닿아 있는 동안 캔버스를 움직이지 않는다. 펜으로만 그릴 때 켠다. */
    yieldsToStylus: Boolean = false,
    /** 새 비트맵이 화면에 꽂힌 뒤에 불린다. 미리보기를 그때 거두면 선이 비는 프레임이 없다. */
    onBaked: () -> Unit = {},
    /**
     * 지금 지우고 있는 자리. **그리는 단계에서 읽는다** — 점이 하나 늘 때마다 recomposition 하면
     * 손가락을 따라가지 못한다.
     */
    erasesInProgress: () -> List<ThumbnailStroke.Erase> = { emptyList() },
    /** 캔버스와 **같은 좌표계**에서 그려야 하는 것 — 자르기 틀, 지우개 커서 같은 것이다. */
    overlay: @Composable BoxScope.() -> Unit = {},
) {
    val baked = rememberBakedDocument(
        document = document,
        images = images,
        pixelSource = pixelSource,
        onBaked = onBaked,
    )
    val density = LocalDensity.current
    val documentSize = IntSize(width = document.canvasWidthPx, height = document.canvasHeightPx)

    Box(
        modifier = modifier
            .clipToBounds()
            .background(MaterialTheme.colorScheme.background)
            .onSizeChanged { viewport.onLayout(containerSize = it, documentSize = documentSize) }
            .pointerInput(viewport, allowOneFingerPan, yieldsToStylus) {
                detectThumbnailCanvasTransform(
                    allowOneFinger = allowOneFingerPan,
                    yieldsToStylus = yieldsToStylus,
                ) { centroid, pan, zoom ->
                    viewport.transform(centroid = centroid, pan = pan, zoom = zoom)
                }
            }
            .pointerInput(viewport) {
                detectTapGestures(onDoubleTap = { viewport.fitToVisibleArea() })
            },
    ) {
        if (baked != null) {
            Canvas(
                modifier = Modifier
                    // 컨테이너보다 커도 잘리지 않게 제약 밖으로 둔다. 보이는 범위는 변환이 정한다.
                    .wrapContentSize(align = Alignment.TopStart, unbounded = true)
                    .size(
                        width = with(density) { document.canvasWidthPx.toDp() },
                        height = with(density) { document.canvasHeightPx.toDp() },
                    )
                    .graphicsLayer {
                        scaleX = viewport.scale
                        scaleY = viewport.scale
                        translationX = viewport.offset.x
                        translationY = viewport.offset.y
                        transformOrigin = TransformOrigin(pivotFractionX = 0f, pivotFractionY = 0f)
                    },
            ) {
                drawImage(image = baked.base, topLeft = Offset.Zero)
                drawPenLayer(pen = baked.pen, erases = erasesInProgress())
            }
        }

        CanvasBoundsOverlay(viewport = viewport, color = MaterialTheme.colorScheme.outline)

        overlay()
    }
}

/**
 * 펜 레이어를 올린다. 지우는 중이면 **그 자리만** 오프스크린에서 비워, 지워진 데서 아래 그림이
 * 바로 드러난다.
 *
 * 구멍 안과 밖을 나눠 그린다 — 같은 자리를 두 번 겹쳐 그리면 반투명한 획이 진해진다.
 */
private fun DrawScope.drawPenLayer(pen: ImageBitmap?, erases: List<ThumbnailStroke.Erase>) {
    if (pen == null) return

    val hole = erases.bounds()
    if (hole == null) {
        drawImage(image = pen, topLeft = Offset.Zero)
        return
    }

    clipRect(
        left = hole.left,
        top = hole.top,
        right = hole.right,
        bottom = hole.bottom,
        clipOp = ClipOp.Difference,
    ) {
        drawImage(image = pen, topLeft = Offset.Zero)
    }

    // 지우는 자리로 좁혀 연다. 획이 길어져도 비용이 캔버스 한 장을 넘지 않는다.
    clipRect(left = hole.left, top = hole.top, right = hole.right, bottom = hole.bottom) {
        drawContext.canvas.saveLayer(bounds = hole, paint = Paint())
        drawImage(image = pen, topLeft = Offset.Zero)
        erases.forEach { drawThumbnailStroke(it) }
        drawContext.canvas.restore()
    }
}

/** 지우는 자리를 감싸는 사각형. 굵기 절반에 1px 을 더해 끝이 잘리지 않게 한다. */
private fun List<ThumbnailStroke.Erase>.bounds(): Rect? {
    var left = Float.POSITIVE_INFINITY
    var top = Float.POSITIVE_INFINITY
    var right = Float.NEGATIVE_INFINITY
    var bottom = Float.NEGATIVE_INFINITY

    forEach { stroke ->
        val margin = stroke.widthPx / 2f + 1f
        stroke.points.forEach { point ->
            left = minOf(left, point.x - margin)
            top = minOf(top, point.y - margin)
            right = maxOf(right, point.x + margin)
            bottom = maxOf(bottom, point.y + margin)
        }
    }

    if (left > right) return null
    return Rect(left = left, top = top, right = right, bottom = bottom)
}

/** 어디까지가 저장되는 범위인지 보여 준다. 줌과 함께 굵어지지 않게 변환 밖에서 그린다. */
@Composable
private fun BoxScope.CanvasBoundsOverlay(
    viewport: ThumbnailViewportState,
    color: Color,
) {
    Canvas(modifier = Modifier.matchParentSize()) {
        if (viewport.documentSize.width == 0) return@Canvas
        drawRect(
            color = color,
            topLeft = viewport.offset,
            size = Size(
                width = viewport.documentSize.width * viewport.scale,
                height = viewport.documentSize.height * viewport.scale,
            ),
            style = Stroke(width = 1.dp.toPx()),
        )
    }
}

/** 바탕·그림과 펜을 따로 굽는다. 펜이 없는 문서는 비트맵도 한 장만 든다. */
private class BakedThumbnail(val base: ImageBitmap, val pen: ImageBitmap?)

/**
 * 문서가 바뀔 때만 다시 굽는다. 굽는 동안에는 **이전 것을 그대로 두어** 깜빡이지 않는다.
 * 2048px 까지 가는 일이라 메인 스레드에서 떼어 낸다.
 */
@Composable
private fun rememberBakedDocument(
    document: ThumbnailEditDocument,
    images: Map<String, ImageBitmap>,
    pixelSource: ThumbnailPixelSource,
    onBaked: () -> Unit,
): BakedThumbnail? {
    var baked by remember { mutableStateOf<BakedThumbnail?>(null) }
    val currentOnBaked by rememberUpdatedState(onBaked)

    LaunchedEffect(document, images) {
        baked = withContext(Dispatchers.Default) {
            BakedThumbnail(
                base = renderThumbnailImageBase(document = document, images = images),
                pen = renderThumbnailPenLayer(document),
            )
        }
        baked?.let { pixelSource.update(base = it.base, pen = it.pen) }
        currentOnBaked()
    }
    return baked
}

@Preview
@Composable
private fun ThumbnailCanvasPreview() {
    JellyTubeTheme {
        ThumbnailCanvasView(
            document = ThumbnailEditDocument.empty(),
            images = emptyMap(),
            modifier = Modifier.fillMaxSize(),
        )
    }
}
