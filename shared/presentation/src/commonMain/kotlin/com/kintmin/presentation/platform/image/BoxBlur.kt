package com.kintmin.presentation.platform.image

/**
 * 가로·세로 상자 흐림을 세 번 겹쳐 가우시안에 가깝게 흐린다. 가장자리는 끝 픽셀을 늘려 쓴다.
 * 색이 premultiply 돼 있어야 한다 — 아니면 투명한 픽셀의 색이 번져 가장자리가 어두워진다.
 */
internal fun boxBlur(pixels: IntArray, width: Int, height: Int, radius: Int): IntArray {
    if (radius <= 0 || width <= 0 || height <= 0) return pixels.copyOf()
    val front = pixels.copyOf()
    val back = IntArray(pixels.size)
    repeat(PASS_COUNT) {
        blurLines(front, back, width, height, radius, horizontal = true)
        blurLines(back, front, width, height, radius, horizontal = false)
    }
    return front
}

private fun blurLines(src: IntArray, dst: IntArray, width: Int, height: Int, radius: Int, horizontal: Boolean) {
    val lineCount = if (horizontal) height else width
    val length = if (horizontal) width else height
    val window = 2 * radius + 1

    for (line in 0 until lineCount) {
        fun at(i: Int): Int {
            val clamped = i.coerceIn(0, length - 1)
            return if (horizontal) line * width + clamped else clamped * width + line
        }

        val sums = IntArray(4)
        for (k in -radius..radius) addChannels(sums, src[at(k)], sign = 1)
        for (i in 0 until length) {
            dst[at(i)] = packChannels(sums, window)
            addChannels(sums, src[at(i + radius + 1)], sign = 1)
            addChannels(sums, src[at(i - radius)], sign = -1)
        }
    }
}

private fun addChannels(sums: IntArray, pixel: Int, sign: Int) {
    for (c in 0 until 4) sums[c] += sign * ((pixel ushr (c * 8)) and 0xFF)
}

private fun packChannels(sums: IntArray, window: Int): Int {
    var pixel = 0
    for (c in 0 until 4) pixel = pixel or (((sums[c] + window / 2) / window) shl (c * 8))
    return pixel
}

private const val PASS_COUNT = 3

internal fun premultiplyArgb(pixels: IntArray): IntArray = IntArray(pixels.size) { i ->
    val pixel = pixels[i]
    val alpha = pixel ushr 24
    mapRgb(pixel) { channel -> (channel * alpha + 127) / 255 }
}

internal fun unpremultiplyArgb(pixels: IntArray): IntArray = IntArray(pixels.size) { i ->
    val pixel = pixels[i]
    val alpha = pixel ushr 24
    if (alpha == 0) 0 else mapRgb(pixel) { channel -> minOf(255, (channel * 255 + alpha / 2) / alpha) }
}

private inline fun mapRgb(pixel: Int, transform: (Int) -> Int): Int {
    var result = pixel and 0xFF000000.toInt()
    for (shift in intArrayOf(0, 8, 16)) result = result or (transform((pixel ushr shift) and 0xFF) shl shift)
    return result
}
