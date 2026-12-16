package com.kintmin.presentation.ui.thumbnail_edit.tool

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.presentation.designsystem.component.JellyTubeSliderDefaults
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme

/**
 * 도구 설정의 슬라이더 한 줄. **지금 값을 숫자로도 보여 준다** — 어디까지 올렸는지 알아야 한다.
 *
 * 이름과 값을 슬라이더 위에 둔다. 한 줄에 나란히 두면 글자 길이가 줄마다 달라 슬라이더의 시작과
 * 끝이 어긋나고, 같은 값인데도 손잡이 자리가 달라 보인다.
 */
@Composable
internal fun LabeledSlider(
    label: String,
    value: Float,
    valueText: String,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Slider(
            colors = JellyTubeSliderDefaults.colors(),
            modifier = Modifier.fillMaxWidth(),
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange,
        )
    }
}

@Preview
@Composable
private fun LabeledSliderPreview() {
    JellyTubeTheme {
        Column {
            LabeledSlider(
                label = "굵기",
                value = 8f,
                valueText = "8px",
                valueRange = 1f..64f,
                onValueChange = {},
            )
            LabeledSlider(
                label = "투명도",
                value = 1f,
                valueText = "100%",
                valueRange = 0f..1f,
                onValueChange = {},
            )
        }
    }
}
