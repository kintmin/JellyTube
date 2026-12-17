package com.kintmin.presentation.ui.thumbnail_edit.palette

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme

/**
 * 색을 직접 고르는 뷰. **세로는 한 열, 가로는 두 열이다** — 세로는 폭이, 가로는 높이가 모자란다.
 *
 * [onColorChange] 는 끄는 동안 여러 번 불리고 [onFinished] 가 끌기 하나를 닫는다. 한 번에 정해지는
 * 입력(최근 색)은 둘을 연달아 부른다.
 */
@Composable
fun ThumbnailColorPalette(
    argb: Int,
    recentColors: List<Int>,
    isPicking: Boolean,
    isLandscape: Boolean,
    onColorChange: (Int) -> Unit,
    onFinished: () -> Unit,
    onToggleEyedropper: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
) {
    var held by remember { mutableStateOf(ThumbnailHsv.fromArgb(argb)) }
    val hsv = held.syncedWith(argb)
    val changeHsv = { next: ThumbnailHsv ->
        held = next
        onColorChange(next.toArgb())
    }

    val header = @Composable {
        PaletteHeader(argb = argb, onBack = onBack, onColorChange = onColorChange, onFinished = onFinished)
    }
    val gradient = @Composable { gradientModifier: Modifier ->
        ThumbnailGradientArea(
            hsv = hsv,
            onHsvChange = changeHsv,
            onFinished = onFinished,
            modifier = gradientModifier,
        )
    }
    val hueBar = @Composable {
        ThumbnailHueBar(
            hue = hsv.hue,
            onHueChange = { changeHsv(hsv.copy(hue = it)) },
            onFinished = onFinished,
            modifier = Modifier
                .fillMaxWidth()
                .height(HUE_BAR_HEIGHT_DP.dp),
        )
    }
    val rgbRows = @Composable {
        ThumbnailRgbRows(argb = argb, onColorChange = onColorChange, onFinished = onFinished)
    }
    val strip = @Composable {
        ThumbnailColorStrip(
            argb = argb,
            recentColors = recentColors,
            isPicking = isPicking,
            onClickRecent = {
                onColorChange(it)
                onFinished()
            },
            onToggleEyedropper = onToggleEyedropper,
        )
    }

    if (isLandscape) {
        Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(modifier = Modifier.width(LANDSCAPE_GRADIENT_WIDTH_DP.dp)) {
                    gradient(
                        Modifier
                            .fillMaxWidth()
                            .height(LANDSCAPE_GRADIENT_HEIGHT_DP.dp)
                    )
                    hueBar()
                }
                Column(modifier = Modifier.weight(1f)) {
                    header()
                    rgbRows()
                }
            }
            strip()
        }
    } else {
        Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            header()
            gradient(
                Modifier
                    .fillMaxWidth()
                    .height(PORTRAIT_GRADIENT_HEIGHT_DP.dp)
            )
            hueBar()
            rgbRows()
            strip()
        }
    }
}

@Composable
private fun PaletteHeader(
    argb: Int,
    onBack: (() -> Unit)?,
    onColorChange: (Int) -> Unit,
    onFinished: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(imageVector = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "설정으로 돌아가기")
            }
        } else {
            Spacer(modifier = Modifier)
        }
        ThumbnailHexField(argb = argb, onColorChange = onColorChange, onFinished = onFinished)
    }
}

private const val HUE_BAR_HEIGHT_DP = 36
private const val PORTRAIT_GRADIENT_HEIGHT_DP = 112
private const val LANDSCAPE_GRADIENT_WIDTH_DP = 152
private const val LANDSCAPE_GRADIENT_HEIGHT_DP = 148

@Preview
@Composable
private fun ThumbnailColorPalettePortraitPreview() {
    JellyTubeTheme {
        Surface {
            ThumbnailColorPalette(
                argb = 0xFF1E88E5.toInt(),
                recentColors = listOf(0xFFE53935.toInt(), 0xFFFDD835.toInt()),
                isPicking = false,
                isLandscape = false,
                onColorChange = {},
                onFinished = {},
                onToggleEyedropper = {},
                onBack = {},
            )
        }
    }
}

@Preview(widthDp = 420, heightDp = 260)
@Composable
private fun ThumbnailColorPaletteLandscapePreview() {
    JellyTubeTheme {
        Surface {
            ThumbnailColorPalette(
                argb = 0xFF1E88E5.toInt(),
                recentColors = listOf(0xFFE53935.toInt()),
                isPicking = true,
                isLandscape = true,
                onColorChange = {},
                onFinished = {},
                onToggleEyedropper = {},
                onBack = {},
            )
        }
    }
}
