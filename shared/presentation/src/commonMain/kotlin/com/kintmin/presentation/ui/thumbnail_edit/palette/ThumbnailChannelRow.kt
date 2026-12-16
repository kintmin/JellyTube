package com.kintmin.presentation.ui.thumbnail_edit.palette

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.designsystem.component.JellyTubeSliderDefaults
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme

/** R·G·B 슬라이더 세 줄. 같은 줄의 칸에 숫자를 쳐도 된다. */
@Composable
internal fun ThumbnailRgbRows(
    argb: Int,
    onColorChange: (Int) -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        ChannelRow(
            label = "R",
            value = argb shr 16 and 0xFF,
            onValueChange = { onColorChange(opaqueArgb(it, argb shr 8 and 0xFF, argb and 0xFF)) },
            onFinished = onFinished,
        )
        ChannelRow(
            label = "G",
            value = argb shr 8 and 0xFF,
            onValueChange = { onColorChange(opaqueArgb(argb shr 16 and 0xFF, it, argb and 0xFF)) },
            onFinished = onFinished,
        )
        ChannelRow(
            label = "B",
            value = argb and 0xFF,
            onValueChange = { onColorChange(opaqueArgb(argb shr 16 and 0xFF, argb shr 8 and 0xFF, it)) },
            onFinished = onFinished,
        )
    }
}

@Composable
private fun ChannelRow(
    label: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    onFinished: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            modifier = Modifier.width(16.dp),
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Slider(
            colors = JellyTubeSliderDefaults.colors(),
            modifier = Modifier.weight(1f),
            value = value.toFloat(),
            onValueChange = { onValueChange(it.toInt()) },
            onValueChangeFinished = onFinished,
            valueRange = 0f..255f,
        )
        ThumbnailChannelField(value = value, onValueChange = onValueChange, onFinished = onFinished)
    }
}

@Preview
@Composable
private fun ThumbnailRgbRowsPreview() {
    JellyTubeTheme {
        ThumbnailRgbRows(argb = 0xFF8040C8.toInt(), onColorChange = {}, onFinished = {})
    }
}
