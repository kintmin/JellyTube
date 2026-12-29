package com.kintmin.domain.melody_studio.rule

import kotlin.math.PI
import kotlin.math.exp

/** 피아노의 줄과 공명판과 치지 않은 줄을 섞어 음색을 다듬고, 절반이던 표본율을 되돌린다. */
internal class PianoOutlet(rate: Double) {

    private val rumble = exp(-2 * PI * 55 / rate)
    private val presence = 1 - exp(-2 * PI * 1_100 / rate)
    private val bright = 1 - exp(-2 * PI * 4_400 / rate)
    private val state = DoubleArray(10)
    private val pastLeft = DoubleArray(6)
    private val pastRight = DoubleArray(6)

    fun reset() {
        state.fill(0.0)
        pastLeft.fill(0.0)
        pastRight.fill(0.0)
    }

    fun process(
        left: DoubleArray,
        right: DoubleArray,
        mid: DoubleArray,
        side: DoubleArray,
        freeLeft: DoubleArray,
        freeRight: DoubleArray,
        out: FloatArray,
    ) {
        for (n in left.indices) {
            // 휴대폰 스피커처럼 좌우가 합쳐지면 양옆의 울림이 사라지고 가운데만 남아, 건반마다 크기가 고르다
            val center = mid[n] * MID
            val edge = side[n] * SIDE
            widen(shape(0, left[n] * DIRECT + center + edge + freeLeft[n] * FREE), pastLeft, out, n * 4)
            widen(shape(5, right[n] * DIRECT + center - edge + freeRight[n] * FREE), pastRight, out, n * 4 + 1)
        }
    }

    private fun shape(s: Int, x: Double): Double {
        val high = rumble * (state[s + 1] + x - state[s])
        state[s] = x
        state[s + 1] = high
        // 공명판은 1kHz 위에서 소리를 더 잘 내보낸다
        state[s + 2] += presence * (high - state[s + 2])
        state[s + 3] += bright * (high + PRESENCE * (high - state[s + 2]) - state[s + 3])
        state[s + 4] += bright * (state[s + 3] - state[s + 4])
        return state[s + 4]
    }

    /** 표본 사이를 둘레의 여섯 점으로 이어 채운다. */
    private fun widen(x: Double, past: DoubleArray, out: FloatArray, at: Int) {
        for (i in 0 until 5) past[i] = past[i + 1]
        past[5] = x
        out[at] = past[2].toFloat()
        out[at + 2] = (0.5859375 * (past[2] + past[3]) - 0.09765625 * (past[1] + past[4]) + 0.01171875 * (past[0] + past[5])).toFloat()
    }

    private companion object {
        const val DIRECT = 0.8
        const val MID = 0.34
        const val SIDE = 0.26
        const val FREE = 0.006
        const val PRESENCE = 1.2
    }
}
