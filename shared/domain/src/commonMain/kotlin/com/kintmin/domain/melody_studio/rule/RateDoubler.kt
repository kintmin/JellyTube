package com.kintmin.domain.melody_studio.rule

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** 절반의 표본율로 만든 소리를 원래대로 되돌린다. 피아노의 것은 9kHz 위가 없는 소리에 맞춰져 함께 쓰지 못한다. */
internal class RateDoubler {

    private val past = DoubleArray(BlockSynth.BLOCK + REACH * 2)

    fun reset() = past.fill(0.0)

    /** [half] 를 되돌린 것에 원래 표본율의 [full] 을 더해 [out] 에 담는다. */
    fun process(half: DoubleArray, full: DoubleArray, out: FloatArray) {
        past.copyInto(past, 0, BlockSynth.BLOCK, BlockSynth.BLOCK + REACH * 2)
        half.copyInto(past, REACH * 2)
        for (i in 0 until BlockSynth.BLOCK) {
            val c = i + REACH - 1
            var mid = 0.0
            for (k in 0 until REACH) mid += TAPS[k] * (past[c - k] + past[c + 1 + k])
            out[i * 2] = (past[c] + full[i * 2]).toFloat()
            out[i * 2 + 1] = (mid + full[i * 2 + 1]).toFloat()
        }
    }

    private companion object {
        const val REACH = 12

        /** 가운데에서 바깥으로 가는 반대역 필터의 계수. */
        val TAPS: DoubleArray = DoubleArray(REACH) { k ->
            val x = k + 0.5
            sin(PI * x) / (PI * x) * (0.42 + 0.5 * cos(PI * x / REACH) + 0.08 * cos(2 * PI * x / REACH))
        }.let { t -> DoubleArray(t.size) { t[it] / (2 * t.sum()) } }
    }
}
