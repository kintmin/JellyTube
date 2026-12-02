package com.kintmin.presentation.ui.thumbnail_edit.tool

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.theme.JellyTubeTheme

/** 도구 설정의 슬라이더 한 줄. **지금 값을 숫자로도 보여 준다** — 어디까지 올렸는지 알아야 한다. */
@Composable
internal fun LabeledSlider(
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

@Preview
@Composable
private fun LabeledSliderPreview() {
    JellyTubeTheme {
        LabeledSlider(
            label = "굵기",
            value = 8f,
            valueText = "8px",
            valueRange = 1f..64f,
            onValueChange = {},
        )
    }
}
