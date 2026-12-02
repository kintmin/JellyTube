package com.kintmin.presentation.extension

private const val UNIT_STEP = 1_000.0

/** 소수 둘째 자리로 반올림했을 때 1,000 이 되는 값은 다음 단위로 올린다 — "1000KB" 로 보이지 않게. */
private const val UNIT_MAX = 999.995

/** 담기는 가장 큰 단위로 소수 둘째 자리까지. 음원 파일이라 KB 아래와 GB 위는 쓰지 않는다. */
fun Long.toFileSizeText(): String {
    val kilobytes = this / UNIT_STEP
    val megabytes = kilobytes / UNIT_STEP
    val gigabytes = megabytes / UNIT_STEP

    return when {
        kilobytes < UNIT_MAX -> "${kilobytes.toTrimmedFixed()}KB"
        megabytes < UNIT_MAX -> "${megabytes.toTrimmedFixed()}MB"
        else -> "${gigabytes.toTrimmedFixed()}GB"
    }
}

private fun Double.toTrimmedFixed(): String =
    toFloat().toFixed(digits = 2).trimEnd('0').trimEnd('.')
