package com.kintmin.presentation.ui.thumbnail_edit.palette

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 그라데이션 팔레트의 색 표현. 색조 0~360, 채도·명도 0~1.
 *
 * 검정과 회색은 색조가 달라도 같은 RGB 라 RGB 에서 다시 계산하면 색조 바가 튄다. 팔레트가 이 값을
 * 따로 들고 밖에서 색이 바뀔 때만 [syncedWith] 로 맞춘다.
 */
data class ThumbnailHsv(
    val hue: Float,
    val saturation: Float,
    val value: Float,
) {

    fun toArgb(): Int {
        val sectorPosition = hue.coerceIn(0f, MAX_HUE) / 60f
        val saturation = saturation.coerceIn(0f, 1f)
        val value = value.coerceIn(0f, 1f)
        val chroma = value * saturation
        val second = chroma * (1f - abs(sectorPosition % 2f - 1f))
        val base = value - chroma

        val (red, green, blue) = when (sectorPosition.toInt()) {
            0 -> Triple(chroma, second, 0f)
            1 -> Triple(second, chroma, 0f)
            2 -> Triple(0f, chroma, second)
            3 -> Triple(0f, second, chroma)
            4 -> Triple(second, 0f, chroma)
            else -> Triple(chroma, 0f, second)
        }
        return opaqueArgb(
            red = ((red + base) * 255f).roundToInt(),
            green = ((green + base) * 255f).roundToInt(),
            blue = ((blue + base) * 255f).roundToInt(),
        )
    }

    /** [argb] 가 지금 값과 같은 색이면 그대로 둔다 — 색조를 잃지 않는다. 다른 색일 때만 새로 계산한다. */
    fun syncedWith(argb: Int): ThumbnailHsv =
        if (toArgb() == (argb or OPAQUE_ALPHA)) this else fromArgb(argb)

    companion object {

        const val MAX_HUE = 360f

        fun fromArgb(argb: Int): ThumbnailHsv {
            val red = (argb shr 16 and 0xFF) / 255f
            val green = (argb shr 8 and 0xFF) / 255f
            val blue = (argb and 0xFF) / 255f
            val max = maxOf(red, green, blue)
            val delta = max - minOf(red, green, blue)

            val hue = when {
                delta == 0f -> 0f
                max == red -> 60f * (((green - blue) / delta + 6f) % 6f)
                max == green -> 60f * ((blue - red) / delta + 2f)
                else -> 60f * ((red - green) / delta + 4f)
            }
            return ThumbnailHsv(
                hue = hue,
                saturation = if (max == 0f) 0f else delta / max,
                value = max,
            )
        }
    }
}

internal const val OPAQUE_ALPHA: Int = 0xFF000000.toInt()

internal fun opaqueArgb(red: Int, green: Int, blue: Int): Int =
    OPAQUE_ALPHA or (red.coerceIn(0, 255) shl 16) or (green.coerceIn(0, 255) shl 8) or blue.coerceIn(0, 255)
