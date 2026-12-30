package com.kintmin.domain.melody_studio.rule

import kotlin.math.exp

/** 피아노에서 치지 않은 줄들. 공명판의 흔들림을 받아 따라 울린다. */
internal class FreeStrings(rate: Double, tunings: List<Tuning>) {

    /** 낮은 소리는 [low] 초, [highHertz] 는 [high] 초에 걸쳐 1/e 로 잦아드는 줄. */
    class Tuning(val hertz: Double, val low: Double, val high: Double, val highHertz: Double)

    private val lines = Array(tunings.size) { DoubleArray((rate / tunings[it].hertz + 0.5).toInt()) }
    private val losses = Array(tunings.size) { i -> tunings[i].let { LoopLoss(lines[i].size / rate, it.low, it.high, it.highHertz, rate) } }
    private val damped = DoubleArray(tunings.size) { exp(-lines[it].size / rate / DAMPED_SECONDS) }
    private val at = IntArray(tunings.size)
    private val memory = DoubleArray(tunings.size)

    fun reset() {
        for (line in lines) line.fill(0.0)
        memory.fill(0.0)
    }

    /** [openness] 는 댐퍼가 들린 정도다. 0 이면 곧 멎고 1 이면 마음껏 울린다. */
    fun addTo(outLeft: DoubleArray, outRight: DoubleArray, inLeft: DoubleArray, inRight: DoubleArray, openness: Double) {
        for (i in lines.indices) {
            val line = lines[i]
            val gain = losses[i].gain * (damped[i] + (1 - damped[i]) * openness)
            val keep = losses[i].keep
            // 줄마다 좌우의 부호를 달리해야 한쪽으로 쏠리지 않고 넓게 들린다
            val input = if (i % 2 == 0) inLeft else inRight
            val toLeft = if (i % 4 < 2) 1.0 else -1.0
            val toRight = if ((i / 2 + i) % 2 == 0) 1.0 else -1.0
            var m = memory[i]
            var p = at[i]
            for (n in outLeft.indices) {
                m = line[p] * gain + m * keep
                line[p] = input[n] + m
                p = if (p + 1 == line.size) 0 else p + 1
                outLeft[n] += m * toLeft
                outRight[n] += m * toRight
            }
            memory[i] = m
            at[i] = p
        }
    }

    private companion object {
        const val DAMPED_SECONDS = 0.06
    }
}
