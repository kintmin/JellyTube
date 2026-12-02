package com.kintmin.presentation.ui.thumbnail_edit.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditDocument
import com.kintmin.presentation.theme.JellyTubeTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 편집 캔버스. 문서를 비트맵으로 구워 두고 그 한 장만 그린다 — 획이 늘어도 프레임마다 다시
 * 그리지 않는다. 저장할 때와 **같은 함수**로 굽기 때문에 보이는 것이 곧 저장되는 것이다.
 *
 * 줌과 이동은 [androidx.compose.ui.graphics.graphicsLayer] 의 속성만 바꾼다. 람다 안에서 값을
 * 읽으므로 제스처가 recomposition 을 일으키지 않는다.
 */
@Composable
fun ThumbnailCanvasView(
    document: ThumbnailEditDocument,
    images: Map<String, ImageBitmap>,
    modifier: Modifier = Modifier,
    viewport: ThumbnailViewportState = rememberThumbnailViewportState(),
) {
    val baked = rememberBakedDocument(document = document, images = images)
    val density = LocalDensity.current
    val documentSize = IntSize(width = document.canvasWidthPx, height = document.canvasHeightPx)

    Box(
        modifier = modifier
            .clipToBounds()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .onSizeChanged { viewport.onLayout(containerSize = it, documentSize = documentSize) }
            .pointerInput(viewport) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    viewport.transform(centroid = centroid, pan = pan, zoom = zoom)
                }
            }
            .pointerInput(viewport) {
                detectTapGestures(onDoubleTap = { viewport.fitToContainer() })
            },
    ) {
        if (baked != null) {
            Image(
                bitmap = baked,
                contentDescription = "편집 중인 썸네일",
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
                // 도트 단위로 다루는 그림이라 보간하면 경계가 흐려진다.
                filterQuality = FilterQuality.None,
            )
        }

        CanvasBoundsOverlay(viewport = viewport, color = MaterialTheme.colorScheme.outline)

        FilledTonalIconButton(
            onClick = { viewport.fitToContainer() },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
        ) {
            Icon(imageVector = Icons.Rounded.FitScreen, contentDescription = "전체 맞춤")
        }
    }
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

/**
 * 문서가 바뀔 때만 다시 굽는다. 굽는 동안에는 **이전 것을 그대로 두어** 깜빡이지 않는다.
 * 2048px 까지 가는 일이라 메인 스레드에서 떼어 낸다.
 */
@Composable
private fun rememberBakedDocument(
    document: ThumbnailEditDocument,
    images: Map<String, ImageBitmap>,
): ImageBitmap? {
    var baked by remember { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(document, images) {
        baked = withContext(Dispatchers.Default) {
            renderThumbnailDocument(document = document, images = images)
        }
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
