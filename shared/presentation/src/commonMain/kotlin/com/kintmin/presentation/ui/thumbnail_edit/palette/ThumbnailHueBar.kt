package com.kintmin.presentation.ui.thumbnail_edit.palette

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.ui.thumbnail_edit.thumbnailCursorCore
import com.kintmin.presentation.ui.thumbnail_edit.thumbnailCursorEdge

/** 색조를 고르는 바. 손가락이 닿을 높이는 크게 두고 그려지는 띠는 그보다 얇다. */
@Composable
internal fun ThumbnailHueBar(
    hue: Float,
    onHueChange: (Float) -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnChange by rememberUpdatedState(onHueChange)
    val currentOnFinished by rememberUpdatedState(onFinished)

    Canvas(
        modifier = modifier
            .semantics { contentDescription = "색조" }
            .pointerInput(Unit) {
                detectColorDrag(
                    onPosition = { position ->
                        currentOnChange((position.x / size.width).coerceIn(0f, 1f) * ThumbnailHsv.MAX_HUE)
                    },
                    onFinished = { currentOnFinished() },
                )
            },
    ) {
        val barHeight = BAR_HEIGHT_DP.dp.toPx()
        val barTop = (size.height - barHeight) / 2f
        drawRoundRect(
            brush = Brush.horizontalGradient(colors = (0..6).map { Color.hsv(it * 60f, 1f, 1f) }),
            topLeft = Offset(x = 0f, y = barTop),
            size = Size(width = size.width, height = barHeight),
            cornerRadius = CornerRadius(barHeight / 2f),
        )

        val center = Offset(x = hue / ThumbnailHsv.MAX_HUE * size.width, y = size.height / 2f)
        val radius = THUMB_RADIUS_DP.dp.toPx()
        drawCircle(color = Color.hsv(hue, 1f, 1f), radius = radius, center = center)
        drawCircle(color = thumbnailCursorEdge, radius = radius, center = center, style = Stroke(width = 4.dp.toPx()))
        drawCircle(color = thumbnailCursorCore, radius = radius, center = center, style = Stroke(width = 2.dp.toPx()))
    }
}

private const val BAR_HEIGHT_DP = 16
private const val THUMB_RADIUS_DP = 10

@Preview
@Composable
private fun ThumbnailHueBarPreview() {
    JellyTubeTheme {
        ThumbnailHueBar(
            hue = 200f,
            onHueChange = {},
            onFinished = {},
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp),
        )
    }
}
