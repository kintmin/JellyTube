package com.kintmin.presentation.ui.thumbnail_edit.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.ui.thumbnail_edit.palette.hexOf
import com.kintmin.presentation.ui.thumbnail_edit.thumbnailCursorCore
import com.kintmin.presentation.ui.thumbnail_edit.thumbnailCursorEdge

/**
 * 손가락 밑을 확대해 보여 주는 원. **한 픽셀을 [ZOOM_DP] 로 키우므로** 1px 펜의 선도 짚을 수 있다.
 * 테두리는 집힐 색이고 아래 표기는 그 값이다. 캔버스 밖이면 집을 것이 없다고 알린다.
 */
@Composable
fun ThumbnailLoupe(
    state: ThumbnailEyedropperState,
    pixelSource: ThumbnailPixelSource,
    modifier: Modifier = Modifier,
) {
    val colorArgb = state.colorArgb
    val outsideFill = MaterialTheme.colorScheme.surfaceVariant
    val ringFallback = MaterialTheme.colorScheme.outline
    val base = pixelSource.base
    val pen = pixelSource.pen
    val pixel = state.pixel

    Box(modifier = modifier.size(THUMBNAIL_LOUPE_SIZE_DP.dp), contentAlignment = Alignment.BottomCenter) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val ringWidth = RING_DP.dp.toPx()
            val radius = size.minDimension / 2f
            val center = Offset(x = size.width / 2f, y = size.height / 2f)
            val lens = Path().apply {
                addOval(Rect(center = center, radius = radius - ringWidth))
            }

            clipPath(lens) {
                drawRect(color = outsideFill)
                if (pixel != null && base != null) {
                    val zoom = ZOOM_DP.dp.toPx()
                    withTransform({
                        translate(
                            left = center.x - (pixel.x + 0.5f) * zoom,
                            top = center.y - (pixel.y + 0.5f) * zoom,
                        )
                        scale(scaleX = zoom, scaleY = zoom, pivot = Offset.Zero)
                    }) {
                        drawPixels(base)
                        pen?.let { drawPixels(it) }
                    }
                    drawPixelCell(center = center, sizePx = zoom)
                }
            }

            drawCircle(
                color = colorArgb?.let { Color(it) } ?: ringFallback,
                radius = radius - ringWidth / 2f,
                center = center,
                style = Stroke(width = ringWidth),
            )
            drawCircle(
                color = thumbnailCursorEdge,
                radius = radius - 0.5.dp.toPx(),
                center = center,
                style = Stroke(width = 1.dp.toPx()),
            )
        }

        Surface(
            modifier = Modifier.padding(bottom = 6.dp),
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
        ) {
            Text(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                text = colorArgb?.let { "#${hexOf(it)}" } ?: "취소",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

private fun DrawScope.drawPixels(image: ImageBitmap) {
    drawImage(
        image = image,
        srcSize = IntSize(width = image.width, height = image.height),
        dstSize = IntSize(width = image.width, height = image.height),
        filterQuality = FilterQuality.None,
    )
}

/** 집힐 한 칸을 밝은 선과 어두운 선으로 겹쳐 어느 색 위에서도 보이게 한다. */
private fun DrawScope.drawPixelCell(center: Offset, sizePx: Float) {
    val topLeft = Offset(x = center.x - sizePx / 2f, y = center.y - sizePx / 2f)
    drawRect(color = thumbnailCursorEdge, topLeft = topLeft, size = Size(sizePx, sizePx), style = Stroke(width = 3.dp.toPx()))
    drawRect(color = thumbnailCursorCore, topLeft = topLeft, size = Size(sizePx, sizePx), style = Stroke(width = 1.5.dp.toPx()))
}

const val THUMBNAIL_LOUPE_SIZE_DP = 88
private const val RING_DP = 6
private const val ZOOM_DP = 8

@Preview
@Composable
private fun ThumbnailLoupeOutsidePreview() {
    JellyTubeTheme {
        ThumbnailLoupe(state = ThumbnailEyedropperState(), pixelSource = ThumbnailPixelSource())
    }
}
