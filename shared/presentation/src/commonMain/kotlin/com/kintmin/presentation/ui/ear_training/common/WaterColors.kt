package com.kintmin.presentation.ui.ear_training.common

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.kintmin.designsystem.theme.color.JellyTubePalette

/** 이보다 깊어도 더 어두워지지 않는다. */
private const val DARKEST_DEPTH = 60f

/** 깊이 [depth]m 의 물빛. 위쪽 색이 먼저다. */
internal fun waterColorsAt(depth: Float): List<Color> {
    val darkness = (depth / DARKEST_DEPTH).coerceAtMost(1f)
    return listOf(
        lerp(JellyTubePalette.seaBlue10, JellyTubePalette.deepSea80, darkness),
        lerp(JellyTubePalette.deepSea80, JellyTubePalette.deepSea100, darkness),
    )
}

/** 물 위에 놓는 카드의 바탕. */
internal val waterCardFill = JellyTubePalette.white.copy(alpha = 0.12f)

/** 물 위에서 가장 먼저 눌러 볼 것과 고른 것. 앱의 파란 버튼은 물빛에 묻힌다. */
internal val waterAccentFill = JellyTubePalette.gray100
internal val waterAccentContent = JellyTubePalette.deepSea100
