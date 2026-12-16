package com.kintmin.presentation.extension

import androidx.compose.ui.graphics.Color
import kotlin.math.pow

fun Color.lighten(factor: Float): Color {
    val safe = factor.coerceIn(0f, 1f)
    return Color(
        red = red + (1f - red) * safe,
        green = green + (1f - green) * safe,
        blue = blue + (1f - blue) * safe,
        alpha = 1f,
    )
}

fun Color.darken(factor: Float): Color {
    val safe = factor.coerceIn(0f, 1f)
    val mul = 1f - safe
    return Color(
        red = red * mul,
        green = green * mul,
        blue = blue * mul,
        alpha = 1f,
    )
}

/** WCAG 2 대비비. 밝은 쪽이 분자다. */
internal fun contrastRatio(a: Color, b: Color): Float {
    val one = a.relativeLuminance()
    val other = b.relativeLuminance()
    return (maxOf(one, other) + 0.05f) / (minOf(one, other) + 0.05f)
}

private fun Color.relativeLuminance(): Float =
    (0.2126f * linearize(red)) + (0.7152f * linearize(green)) + (0.0722f * linearize(blue))

private fun linearize(channel: Float): Float =
    if (channel <= 0.03928f) channel / 12.92f else ((channel + 0.055f) / 1.055f).pow(2.4f)
