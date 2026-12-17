package com.kintmin.presentation.ui.thumbnail_edit.tool

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.ui.thumbnail_edit.thumbnailCursorCore
import com.kintmin.presentation.ui.thumbnail_edit.thumbnailCursorEdge
import kotlin.math.roundToInt

/**
 * 지우개의 크기. **펜으로 그린 것만 지운다** — 올린 그림은 직사각형 그대로 쓴다.
 *
 * 크기를 숫자와 함께 **지금 배율에서의 실제 크기**로도 보여 준다. 캔버스 위의 테두리는 손가락에
 * 가려 작을 때 보이지 않으므로, 대기 상태에서 크기를 가늠할 자리가 따로 필요하다.
 */
@Composable
fun ThumbnailEraserSettingsPanel(
    style: ThumbnailEraserStyle,
    /** 지금 배율. **그리는 단계에서 읽는다** — 줌할 때마다 패널을 다시 구성하지 않는다. */
    canvasScale: () -> Float,
    onStyleChange: (ThumbnailEraserStyle) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.padding(horizontal = 16.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.weight(1f)) {
                LabeledSlider(
                    label = "크기",
                    value = style.widthPx,
                    valueText = "${style.widthPx.roundToInt()}px",
                    valueRange = ThumbnailEraserStyle.WIDTH_RANGE,
                    onValueChange = { onStyleChange(style.copy(widthPx = it)) },
                )
            }
            EraserSizePreview(widthPx = style.widthPx, canvasScale = canvasScale)
        }
    }
}

/** 캔버스 위의 테두리와 **같은 모양으로** 그린다 — 같은 것이라는 걸 보고 알 수 있어야 한다. */
@Composable
private fun EraserSizePreview(widthPx: Float, canvasScale: () -> Float) {
    Canvas(modifier = Modifier.size(PREVIEW_BOX_DP.dp)) {
        val maxDiameter = PREVIEW_MAX_DIAMETER_DP.dp.toPx()
        val diameter = (widthPx * canvasScale()).coerceIn(1f, maxDiameter)
        val outline = PREVIEW_OUTLINE_DP.dp.toPx()

        drawCircle(color = thumbnailCursorEdge, radius = diameter / 2f, style = Stroke(width = outline * 2f))
        drawCircle(color = thumbnailCursorCore, radius = diameter / 2f, style = Stroke(width = outline))
    }
}

private const val PREVIEW_BOX_DP = 48f

/** 상자를 넘지 않는 지름. 더 큰 지우개는 옆의 숫자가 이어서 말한다. */
private const val PREVIEW_MAX_DIAMETER_DP = 40f

private const val PREVIEW_OUTLINE_DP = 1.5f

@Preview
@Composable
private fun ThumbnailEraserSettingsPanelPreview() {
    JellyTubeTheme {
        ThumbnailEraserSettingsPanel(
            style = ThumbnailEraserStyle(),
            canvasScale = { 1f },
            onStyleChange = {},
        )
    }
}
