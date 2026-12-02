package com.kintmin.presentation.ui.thumbnail_edit.tool

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.theme.JellyTubeTheme
import kotlin.math.roundToInt

/** 지우개의 크기. **펜으로 그린 것만 지운다** — 올린 그림은 직사각형 그대로 쓴다. */
@Composable
fun ThumbnailEraserSettingsPanel(
    style: ThumbnailEraserStyle,
    onStyleChange: (ThumbnailEraserStyle) -> Unit,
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
        }
    }
}

@Preview
@Composable
private fun ThumbnailEraserSettingsPanelPreview() {
    JellyTubeTheme {
        ThumbnailEraserSettingsPanel(
            style = ThumbnailEraserStyle(),
            onStyleChange = {},
        )
    }
}
