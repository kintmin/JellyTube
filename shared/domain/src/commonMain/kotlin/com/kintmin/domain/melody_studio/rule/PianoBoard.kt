package com.kintmin.domain.melody_studio.rule

import kotlin.math.PI
import kotlin.math.exp

/** 모든 음이 함께 울리는 공명판. */
internal class PianoBoard(rate: Double) {

    private val lines = Array(DELAYS.size) { DoubleArray((DELAYS[it] * rate / 24_000 + 0.5).toInt()) }
    private val losses = Array(DELAYS.size) { LoopLoss(lines[it].size / rate, low = 0.08, high = 0.025, highHertz = 4_000.0, rate) }
    private val gain = DoubleArray(DELAYS.size) { losses[it].gain }
    private val keep = DoubleArray(DELAYS.size) { losses[it].keep }
    private val at = IntArray(DELAYS.size)
    private val memory = DoubleArray(DELAYS.size)
    private val cut = 1 - exp(-2 * PI * 2_500 / rate)
    private val dark = DoubleArray(4)

    fun reset() {
        for (line in lines) line.fill(0.0)
        memory.fill(0.0)
        dark.fill(0.0)
    }

    /** 줄의 힘과 해머의 힘을 받아 울림을 가운데 [mid] 와 양옆 [side] 로 나눠 담고, 그중 높은 소리를 [highMid], [highSide] 에 담는다. */
    fun process(
        left: DoubleArray,
        right: DoubleArray,
        knock: DoubleArray,
        mid: DoubleArray,
        side: DoubleArray,
        highMid: DoubleArray,
        highSide: DoubleArray,
    ) {
        for (n in left.indices) {
            val input = (left[n] + right[n]) * 0.5 + knock[n] * KNOCK
            var sum = 0.0
            var center = 0.0
            var edge = 0.0
            for (i in memory.indices) {
                val m = lines[i][at[i]] * gain[i] + memory[i] * keep[i]
                memory[i] = m
                sum += m
                center += m * OUT_MID[i]
                edge += m * OUT_SIDE[i]
            }
            val base = input - sum / 4
            for (i in memory.indices) {
                // 자기 출력을 그대로 되받으면 음정이 있는 울림이 되어 한 칸씩 밀어 되먹인다
                lines[i][at[i]] = base + memory[if (i == memory.lastIndex) 0 else i + 1]
                at[i] = if (at[i] + 1 == lines[i].size) 0 else at[i] + 1
            }
            mid[n] = center
            side[n] = edge
            highMid[n] = high(center, 0) * TOP
            highSide[n] = high(edge, 2) * TOP
        }
    }

    private fun high(x: Double, s: Int): Double {
        dark[s] += cut * (x - dark[s])
        val once = x - dark[s]
        dark[s + 1] += cut * (once - dark[s + 1])
        return once - dark[s + 1]
    }

    private companion object {
        /** 24kHz 의 표본 수. 서로 나누어떨어지면 울림에 음정이 생긴다. */
        val DELAYS = intArrayOf(19, 47, 97, 149, 197, 269, 373, 389)
        val OUT_MID = doubleArrayOf(1.0, 0.0, 0.0, 1.0, 0.0, 0.0, -1.0, 0.0)
        val OUT_SIDE = doubleArrayOf(0.0, -1.0, 1.0, 0.0, -1.0, 1.0, 0.0, -1.0)

        /** 해머의 힘이 공명판을 바로 울리는 정도. 고음에서 나는 "톡" 소리다. */
        const val KNOCK = 0.1

        /** 맨 위 줄들이 높은 소리를 받는 정도. */
        const val TOP = 4.0
    }
}
