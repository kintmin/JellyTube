package com.kintmin.presentation.ui.thumbnail_edit.tool

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.thumbnailPenColors
import kotlin.math.roundToInt

/** 펜의 굵기·투명도·색. 지금 값이 숫자로도 보여야 어디까지 올렸는지 알 수 있다. */
@Composable
fun ThumbnailPenSettingsPanel(
    style: ThumbnailPenStyle,
    onStyleChange: (ThumbnailPenStyle) -> Unit,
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
                label = "굵기",
                value = style.widthPx,
                valueText = "${style.widthPx.roundToInt()}px",
                valueRange = ThumbnailPenStyle.WIDTH_RANGE,
                onValueChange = { onStyleChange(style.copy(widthPx = it)) },
            )
            LabeledSlider(
                label = "투명도",
                value = style.opacity,
                valueText = "${(style.opacity * 100).roundToInt()}%",
                valueRange = 0.05f..1f,
                onValueChange = { onStyleChange(style.copy(opacity = it)) },
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                thumbnailPenColors.forEach { color ->
                    ColorChip(
                        color = color,
                        isSelected = color.toArgb() == style.colorArgb,
                        onClick = { onStyleChange(style.copy(colorArgb = color.toArgb())) },
                    )
                }
            }
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    valueText: String,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Slider(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
        )
        Text(
            text = valueText,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** 고른 색은 테두리로도 드러낸다 — 색만으로 가르면 비슷한 색끼리 구분되지 않는다. */
@Composable
private fun ColorChip(
    color: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = if (isSelected) "고른 색" else "색" },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(if (isSelected) 32.dp else 28.dp)
                .clip(CircleShape)
                .background(color)
                .border(
                    width = if (isSelected) 3.dp else 1.dp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    shape = CircleShape,
                ),
        )
    }
}

@Preview
@Composable
private fun ThumbnailPenSettingsPanelPreview() {
    JellyTubeTheme {
        ThumbnailPenSettingsPanel(
            style = ThumbnailPenStyle(),
            onStyleChange = {},
        )
    }
}
