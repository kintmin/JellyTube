package com.kintmin.domain.melody_studio.rule

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** 저절로 잦아드는 사인파의 묶음. 넷씩 묶어 풀고, 들리지 않게 된 것은 버린다. */
internal class DecayingSines(size: Int, private val rate: Double) {

    // 넷씩 읽으므로 끝에 0 을 셋 더 둔다
    private val now = DoubleArray(size + 3)
    private val before = DoubleArray(size + 3)
    private val turn = DoubleArray(size + 3)
    private val fade = DoubleArray(size + 3)
    private val lean = DoubleArray(size + 3)
    private val loss = DoubleArray(size + 3)
    private val left = IntArray(size + 3)
    private var count = 0
    private var bend = 0.0

    val isRinging: Boolean get() = count > 0

    fun clear() {
        now.fill(0.0)
        before.fill(0.0)
        turn.fill(0.0)
        fade.fill(0.0)
        count = 0
        bend = 0.0
    }

    /** [cosine], [sine] 은 지금 이 순간의 크기와 위상이다. 바로 다음 표본부터 이어진다. */
    fun add(hertz: Double, sigma: Double, cosine: Double, sine: Double) {
        val size = sqrt(cosine * cosine + sine * sine)
        if (size < INAUDIBLE || hertz > rate * 0.46) return
        val w = 2 * PI * hertz / rate
        val r = exp(-sigma / rate)
        val i = count++
        turn[i] = 2 * r * cos(w)
        fade[i] = r * r
        lean[i] = -2 * r * sin(w) * w
        loss[i] = sigma
        now[i] = cosine
        before[i] = (cosine * cos(w) - sine * sin(w)) / r
        left[i] = min(1e9, ln(size / INAUDIBLE) / sigma * rate).toInt()
    }

    /** 모든 사인파의 높이를 [amount] 만큼(0.01 이면 1%) 함께 옮긴다. 하나씩 삼각함수를 다시 풀지 않고 기울기로 어림한다. */
    fun bendTo(amount: Double) {
        if (abs(amount - bend) < 1e-5) return
        for (i in 0 until count) turn[i] += lean[i] * (amount - bend)
        bend = amount
    }

    /** 손가락이 닿아 더 빨리 멎게 한다. */
    fun damp(extra: Double) {
        val r = exp(-extra / rate)
        for (i in 0 until count) {
            turn[i] *= r
            lean[i] *= r
            fade[i] *= r * r
            left[i] = (left[i] * loss[i] / (loss[i] + extra)).toInt()
            loss[i] += extra
        }
    }

    fun addTo(out: DoubleArray, from: Int, to: Int) {
        if (from >= to) return
        var i = 0
        while (i < count) if (left[i] <= 0) forget(i) else left[i++] -= to - from
        for (k in 0 until count step 4) {
            val t0 = turn[k]; val t1 = turn[k + 1]; val t2 = turn[k + 2]; val t3 = turn[k + 3]
            val f0 = fade[k]; val f1 = fade[k + 1]; val f2 = fade[k + 2]; val f3 = fade[k + 3]
            var a0 = now[k]; var a1 = now[k + 1]; var a2 = now[k + 2]; var a3 = now[k + 3]
            var b0 = before[k]; var b1 = before[k + 1]; var b2 = before[k + 2]; var b3 = before[k + 3]
            for (n in from until to) {
                out[n] += (a0 + a1) + (a2 + a3)
                val c0 = t0 * a0 - f0 * b0; val c1 = t1 * a1 - f1 * b1; val c2 = t2 * a2 - f2 * b2; val c3 = t3 * a3 - f3 * b3
                b0 = a0; b1 = a1; b2 = a2; b3 = a3
                a0 = c0; a1 = c1; a2 = c2; a3 = c3
            }
            now[k] = a0; now[k + 1] = a1; now[k + 2] = a2; now[k + 3] = a3
            before[k] = b0; before[k + 1] = b1; before[k + 2] = b2; before[k + 3] = b3
        }
    }

    private fun forget(i: Int) {
        val j = --count
        now[i] = now[j]; before[i] = before[j]; turn[i] = turn[j]; fade[i] = fade[j]; lean[i] = lean[j]; loss[i] = loss[j]; left[i] = left[j]
        now[j] = 0.0; before[j] = 0.0; turn[j] = 0.0; fade[j] = 0.0
    }

    private companion object {
        /** -100dB. */
        const val INAUDIBLE = 1e-5
    }
}
