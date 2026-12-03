package com.kintmin.presentation.ui.thumbnail_edit.palette

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.thumbnailCursorCore
import com.kintmin.presentation.theme.thumbnailCursorEdge

/** 한 색조 안에서 가로가 채도, 세로가 명도인 면. 짚은 자리의 색이 곧 고른 색이다. */
@Composable
internal fun ThumbnailGradientArea(
    hsv: ThumbnailHsv,
    onHsvChange: (ThumbnailHsv) -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentHsv by rememberUpdatedState(hsv)
    val currentOnChange by rememberUpdatedState(onHsvChange)
    val currentOnFinished by rememberUpdatedState(onFinished)

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .semantics { contentDescription = "채도와 명도" }
            .pointerInput(Unit) {
                detectColorDrag(
                    onPosition = { position ->
                        currentOnChange(
                            currentHsv.copy(
                                saturation = (position.x / size.width).coerceIn(0f, 1f),
                                value = 1f - (position.y / size.height).coerceIn(0f, 1f),
                            )
                        )
                    },
                    onFinished = { currentOnFinished() },
                )
            },
    ) {
        drawRect(
            brush = Brush.horizontalGradient(
                listOf(Color.hsv(hsv.hue, 0f, 1f), Color.hsv(hsv.hue, 1f, 1f))
            )
        )
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color.hsv(0f, 0f, 0f, alpha = 0f), Color.hsv(0f, 0f, 0f))
            )
        )

        // 어떤 색 위에서도 보이게 밝은 선을 어두운 선으로 감싼다.
        val center = Offset(x = hsv.saturation * size.width, y = (1f - hsv.value) * size.height)
        val radius = THUMB_RADIUS_DP.dp.toPx()
        drawCircle(color = Color(hsv.toArgb()), radius = radius, center = center)
        drawCircle(color = thumbnailCursorEdge, radius = radius, center = center, style = Stroke(width = 4.dp.toPx()))
        drawCircle(color = thumbnailCursorCore, radius = radius, center = center, style = Stroke(width = 2.dp.toPx()))
    }
}

private const val THUMB_RADIUS_DP = 10

@Preview
@Composable
private fun ThumbnailGradientAreaPreview() {
    JellyTubeTheme {
        ThumbnailGradientArea(
            hsv = ThumbnailHsv(hue = 200f, saturation = 0.6f, value = 0.8f),
            onHsvChange = {},
            onFinished = {},
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp),
        )
    }
}
