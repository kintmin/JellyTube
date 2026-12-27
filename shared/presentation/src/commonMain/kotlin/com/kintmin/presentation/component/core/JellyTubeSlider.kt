package com.kintmin.presentation.component.core

import com.kintmin.designsystem.component.JellyTubeSliderDefaults
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme

/**
 * 기본 슬라이더는 트랙이 16dp, 손잡이가 44dp 라 화면 안에서 무겁다. 트랙과 손잡이를 줄이고, 눈금과
 * 끝점은 그리지 않는다 — 칸이 많으면(반음 21 칸) 트랙이 점선으로 뒤덮인다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JellyTubeSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    colors: SliderColors = JellyTubeSliderDefaults.colors(),
) {
    val interactionSource = remember { MutableInteractionSource() }
    Slider(
        modifier = modifier,
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange,
        steps = steps,
        onValueChangeFinished = onValueChangeFinished,
        colors = colors,
        interactionSource = interactionSource,
        thumb = {
            SliderDefaults.Thumb(
                interactionSource = interactionSource,
                colors = colors,
                thumbSize = DpSize(4.dp, 24.dp),
            )
        },
        track = { sliderState ->
            SliderDefaults.Track(
                modifier = Modifier.height(6.dp),
                sliderState = sliderState,
                colors = colors,
                drawStopIndicator = null,
                drawTick = { _, _ -> },
                thumbTrackGapSize = 4.dp,
            )
        },
    )
}

@Preview
@Composable
private fun JellyTubeSliderPreview() {
    JellyTubeTheme {
        JellyTubeSlider(value = 0.3f, onValueChange = {})
    }
}
