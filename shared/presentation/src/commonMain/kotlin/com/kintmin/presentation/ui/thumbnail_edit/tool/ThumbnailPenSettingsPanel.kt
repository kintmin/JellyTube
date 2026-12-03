package com.kintmin.presentation.ui.thumbnail_edit.tool

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.ui.thumbnail_edit.palette.ThumbnailColorPalette
import com.kintmin.presentation.ui.thumbnail_edit.palette.ThumbnailColorStrip
import kotlin.math.roundToInt

/** 펜의 굵기·투명도·색. 지금 값이 숫자로도 보여야 어디까지 올렸는지 알 수 있다. */
@Composable
fun ThumbnailPenSettingsPanel(
    style: ThumbnailPenStyle,
    recentColors: List<Int>,
    isPaletteOpen: Boolean,
    isPicking: Boolean,
    isLandscape: Boolean,
    onStyleChange: (ThumbnailPenStyle) -> Unit,
    onTogglePalette: () -> Unit,
    onToggleEyedropper: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.padding(horizontal = 16.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 3.dp,
    ) {
        Column(
            modifier = Modifier
                // 작은 화면에서도 팔레트가 밀려나지 않게 한다. 패널이 받은 높이보다 크면 민다.
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            if (isPaletteOpen) {
                ThumbnailColorPalette(
                    argb = style.colorArgb,
                    recentColors = recentColors,
                    isPicking = isPicking,
                    isLandscape = isLandscape,
                    onColorChange = { onStyleChange(style.copy(colorArgb = it)) },
                    onFinished = {},
                    onToggleEyedropper = onToggleEyedropper,
                    onBack = onTogglePalette,
                )
            } else {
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
                ThumbnailColorStrip(
                    argb = style.colorArgb,
                    recentColors = recentColors,
                    isPicking = isPicking,
                    onClickRecent = { onStyleChange(style.copy(colorArgb = it)) },
                    onToggleEyedropper = onToggleEyedropper,
                    onClickCurrent = onTogglePalette,
                )
            }
        }
    }
}

@Preview
@Composable
private fun ThumbnailPenSettingsPanelPreview() {
    JellyTubeTheme {
        ThumbnailPenSettingsPanel(
            style = ThumbnailPenStyle(),
            recentColors = listOf(0xFFE53935.toInt(), 0xFF1E88E5.toInt()),
            isPaletteOpen = false,
            isPicking = false,
            isLandscape = false,
            onStyleChange = {},
            onTogglePalette = {},
            onToggleEyedropper = {},
        )
    }
}

@Preview
@Composable
private fun ThumbnailPenPalettePreview() {
    JellyTubeTheme {
        ThumbnailPenSettingsPanel(
            style = ThumbnailPenStyle(),
            recentColors = listOf(0xFFE53935.toInt()),
            isPaletteOpen = true,
            isPicking = false,
            isLandscape = false,
            onStyleChange = {},
            onTogglePalette = {},
            onToggleEyedropper = {},
        )
    }
}
