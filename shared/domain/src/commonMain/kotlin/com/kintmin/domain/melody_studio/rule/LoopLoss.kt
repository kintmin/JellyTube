package com.kintmin.domain.melody_studio.rule

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * 한 바퀴 도는 데 [seconds] 가 걸리는 되먹임에 넣는 필터. 낮은 소리는 [low] 초, [highHertz] 는 [high] 초에 걸쳐 1/e 로 잦아들게
 * 한다. [high] 가 [low] 보다 짧지 않으면 값이 터진다.
 */
internal class LoopLoss(seconds: Double, low: Double, high: Double, highHertz: Double, rate: Double) {
    val keep: Double
    val gain: Double

    init {
        val lowLoss = exp(-seconds / low)
        val ratio = (exp(-seconds / high) / lowLoss).pow(2)
        val b = (1 - ratio * cos(2 * PI * highHertz / rate)) / (1 - ratio)
        keep = b - sqrt(b * b - 1)
        gain = lowLoss * (1 - keep)
    }
}
