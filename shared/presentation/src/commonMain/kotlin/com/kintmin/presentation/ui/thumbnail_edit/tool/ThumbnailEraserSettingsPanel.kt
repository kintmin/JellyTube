package com.kintmin.presentation.ui.thumbnail_edit.tool

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.theme.JellyTubeTheme
import kotlin.math.roundToInt

/**
 * 지우개의 크기와 **어느 레이어를 지울지**. 레이어마다 따로 지워야 지운 자리에서 아래 그림이
 * 드러난다.
 */
@Composable
fun ThumbnailEraserSettingsPanel(
    style: ThumbnailEraserStyle,
    layerTarget: ThumbnailLayerTarget,
    imageLayerCount: Int,
    onStyleChange: (ThumbnailEraserStyle) -> Unit,
    onSelectLayer: (ThumbnailLayerTarget) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.padding(horizontal = 16.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 3.dp,
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            LabeledSlider(
                label = "크기",
                value = style.widthPx,
                valueText = "${style.widthPx.roundToInt()}px",
                valueRange = ThumbnailEraserStyle.WIDTH_RANGE,
                onValueChange = { onStyleChange(style.copy(widthPx = it)) },
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = layerTarget == ThumbnailLayerTarget.Pen,
                    onClick = { onSelectLayer(ThumbnailLayerTarget.Pen) },
                    label = { Text(text = "펜") },
                )
                // 아래에서 위로 쌓인 순서 그대로 번호를 붙인다.
                repeat(imageLayerCount) { index ->
                    FilterChip(
                        selected = layerTarget == ThumbnailLayerTarget.Image(index),
                        onClick = { onSelectLayer(ThumbnailLayerTarget.Image(index)) },
                        label = { Text(text = "그림 ${index + 1}") },
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun ThumbnailEraserSettingsPanelPreview() {
    JellyTubeTheme {
        ThumbnailEraserSettingsPanel(
            style = ThumbnailEraserStyle(),
            layerTarget = ThumbnailLayerTarget.Pen,
            imageLayerCount = 2,
            onStyleChange = {},
            onSelectLayer = {},
        )
    }
}
