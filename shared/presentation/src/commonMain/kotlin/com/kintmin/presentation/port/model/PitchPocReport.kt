package com.kintmin.presentation.port.model

/** 음정 PoC 한 번의 측정 결과. [f0Hz] 는 10ms 프레임마다 하나, 0 은 무성이다. */
class PitchPocReport(
    val f0Hz: FloatArray,
    val hopMs: Int,
    val audioSeconds: Double,
    val decodeMs: Long,
    val separationMs: Long,
    val inferenceMs: Long,
    val peakPssMb: Int,
    val batteryTempBefore: Float,
    val batteryTempAfter: Float,
    val batteryLevelBefore: Int,
    val batteryLevelAfter: Int,
    val dumpFilePath: String,
)
