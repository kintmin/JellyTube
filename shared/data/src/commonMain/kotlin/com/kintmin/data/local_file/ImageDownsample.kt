package com.kintmin.data.local_file

internal object ImageDownsample {

    /** 긴 변이 이 값 이상이면 절반으로 줄인다. 2의 거듭제곱으로만 줄이므로 결과는 2048 안팎이 상한이다. */
    private const val SIDE_LIMIT_PX = 2048

    /** 긴 변이 [SIDE_LIMIT_PX] 미만이 될 때까지 필요한 2의 거듭제곱 배율. */
    fun sampleSize(width: Int, height: Int): Int {
        val longSide = maxOf(width, height).toLong()
        var sampleSize = 1
        while (longSide >= SIDE_LIMIT_PX.toLong() * sampleSize) sampleSize *= 2
        return sampleSize
    }

    /** [sampleSize] 로 줄인 뒤의 긴 변. 올림이라 Android 의 샘플링 디코딩과 같은 크기가 나온다. */
    fun targetLongSide(width: Int, height: Int): Int {
        val sampleSize = sampleSize(width, height)
        return (maxOf(width, height) + sampleSize - 1) / sampleSize
    }
}
