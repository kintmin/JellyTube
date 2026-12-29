package com.kintmin.domain.melody_studio.rule

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt

/** 피아노의 음 하나. 해머가 닿아 있는 몇 밀리초만 원래 표본율로 계산하고, 그 뒤로는 배음마다 저절로 잦아든다. */
internal class StruckString(private val sampleRate: Int) {

    private val rate = sampleRate / 2.0

    // 배음마다 하나씩
    private val now = DoubleArray(MAX_MODES)
    private val before = DoubleArray(MAX_MODES)
    private val turn = DoubleArray(MAX_MODES)
    private val fade = DoubleArray(MAX_MODES)
    private val loss = DoubleArray(MAX_MODES)
    private val hertz = DoubleArray(MAX_MODES)
    private val push = DoubleArray(MAX_MODES)
    private val pull = DoubleArray(MAX_MODES)
    private val touch = DoubleArray(MAX_MODES)
    private val audible = IntArray(MAX_MODES)
    private var count = 0

    private val mono = DoubleArray(PianoSynth.BLOCK)
    private var pitch = 0.0
    private var loudness = 0.0
    private var panLeft = 0.0
    private var panRight = 0.0

    private var hammer = 0.0
    private var hammerSpeed = 0.0
    private var mass = 0.0
    private var stiffness = 0.0
    private var exponent = 0.0
    private var compliance = 0.0
    private var surface = 0.0
    private var untouched = 0
    private var grit = 1
    private var isTouching = false
    private var isDamped = false

    var isHeld = false
        private set
    var age = 0L
        private set
    val isActive: Boolean get() = isTouching || count > 0

    fun stop() {
        count = 0
        isTouching = false
        isHeld = false
    }

    fun strike(pitch: Double, velocity: Double) {
        this.pitch = pitch
        val frequency = 440 * 2.0.pow((pitch - 69) / 12)
        val length = between(pitch, 1.92, 0.62, 0.09)
        val density = between(pitch, 0.0182, 0.00634, 0.00519)
        val tension = density * (2 * length * frequency).pow(2)
        val stiff = onKeyboard(pitch, STIFF)
        // 해머는 브리지의 반대쪽 끝 가까이를 친다. 자리를 브리지에서부터 재므로 1 에 가깝다
        val strikeAt = 1 - between(pitch, 0.12, 0.12, 0.0625)
        val key = (pitch + 0.5).toInt()
        val fast = onKeyboard(pitch, FAST)
        val slow = onKeyboard(pitch, SLOW)
        val slowDb = onKeyboard(pitch, SLOW_DB)
        loudness = LEVEL * voicingOf(pitch)

        // 울리던 줄을 다시 치면 앞 음의 배음이 더 많았을 수 있다
        now.fill(0.0)
        before.fill(0.0)
        count = 0
        var give = 0.0
        val perForce = 2 / (length * density)
        val topHertz = min(TOP_HERTZ, sampleRate * 0.225)
        for (k in 1..MAIN_MODES) {
            val hz = frequency * k * sqrt((1 + stiff * k * k) / (1 + stiff))
            if (hz > topHertz) break
            // 실제 줄은 배음마다 잦아드는 빠르기가 들쭉날쭉하다
            val sigma = fast * (1 + (hz / 2_200).pow(1.2)) * exp(0.7 * wobble(key, k, 1))
            val at = sin(k * PI * strikeAt)
            add(hz, sigma, at, perForce, bridge = tension * k * PI / length * loudness, feels = at)
            give += at * push[count - 1]
        }
        for (k in 1..min(count, SLOW_MODES)) {
            // 한 음의 두세 줄은 조금씩 어긋나 있어, 일부는 작게 남아 훨씬 늦게 잦아들며 일렁인다
            val hz = frequency * k * sqrt((1 + stiff * k * k) / (1 + stiff))
            val sigma = slow * (1 + hz / 3_000) * exp(0.5 * wobble(key, k, 4))
            val level = 10.0.pow((10 * wobble(key, k, 2) - slowDb) / 20)
            val detune = wobble(key, k, 3).let { 0.001 * (it + 0.2 * sign(it)) }
            add(hz * (1 + detune), sigma, sin(k * PI * strikeAt), perForce, bridge = tension * k * PI / length * loudness * level, feels = 0.0)
        }

        mass = between(pitch, 0.0049, 0.00297, 0.0022)
        stiffness = between(pitch, 4.0e8, 1.6e12, 1.0e12)
        exponent = between(pitch, 2.3, 3.5, 3.0)
        compliance = 1.0 / sampleRate / sampleRate / mass + give
        hammer = 0.0
        hammerSpeed = 0.35 * 14.0.pow(velocity)
        surface = 0.0
        untouched = 0
        grit = 1
        isTouching = true
        isDamped = false
        isHeld = true
        age = 0
        val angle = (0.5 + ((pitch - 60) / 36).coerceIn(-1.0, 1.0) * 0.12) * PI / 2
        panLeft = cos(angle)
        panRight = sin(angle)
    }

    private fun add(hz: Double, sigma: Double, at: Double, perForce: Double, bridge: Double, feels: Double) {
        val w = 2 * PI * hz / sampleRate
        val r = exp(-sigma / sampleRate)
        turn[count] = 2 * r * cos(w)
        fade[count] = r * r
        push[count] = perForce * at * r * sin(w) / (w * sampleRate) / sampleRate
        pull[count] = bridge
        touch[count] = feels
        loss[count] = sigma
        hertz[count] = hz
        count++
    }

    /** 건반을 놓아 댐퍼가 줄에 내려앉는다. */
    fun damp() {
        isHeld = false
        if (isDamped) return
        isDamped = true
        if (!isTouching) applyDamper()
    }

    /** 높은 배음일수록 먼저 멎고, 굵은 줄일수록 오래 걸린다. */
    private fun applyDamper() {
        val grip = 14 * 2.0.pow((pitch - 36) / 24)
        for (i in 0 until count) {
            val extra = grip * (1 + hertz[i] / 1_500)
            val r = exp(-extra / rate)
            turn[i] *= r
            fade[i] *= r * r
            audible[i] = (audible[i] * loss[i] / (loss[i] + extra)).toInt()
            loss[i] += extra
        }
    }

    /** [from] 부터 [to] 앞까지의 소리와 해머의 힘을 더한다. */
    fun render(left: DoubleArray, right: DoubleArray, knock: DoubleArray, from: Int, to: Int) {
        if (from >= to) return
        mono.fill(0.0, from, to)
        val at = if (isTouching) press(knock, from, to) else from
        if (at < to) ring(at, to)
        for (n in from until to) {
            left[n] += mono[n] * panLeft
            right[n] += mono[n] * panRight
        }
        age += to - from
    }

    /** 해머가 닿아 있는 동안을 계산하고, 떨어졌으면 그 자리를 돌려준다. */
    private fun press(knock: DoubleArray, from: Int, to: Int): Int {
        var n = from
        while (n < to && isTouching) {
            var output = 0.0
            var pressed = 0.0
            repeat(2) {
                val force = hammerForce()
                pressed += force / 2
                output = 0.0
                surface = 0.0
                for (i in 0 until count) {
                    val y = turn[i] * now[i] - fade[i] * before[i] + push[i] * force
                    before[i] = now[i]
                    now[i] = y
                    output += pull[i] * y
                    surface += touch[i] * y
                }
            }
            grit = grit * 1_103_515_245 + 12_345
            val felt = (grit shr 16) / 32_768.0 * FELT
            mono[n] = output + pressed * loudness * felt
            knock[n] += pressed * loudness
            n++
        }
        if (!isTouching) letGo()
        return n
    }

    private fun hammerForce(): Double {
        hammer += hammerSpeed / sampleRate
        val gap = hammer - surface
        if (gap <= 0) {
            if (++untouched > sampleRate * LET_GO_SECONDS) isTouching = false
            return 0.0
        }
        untouched = 0
        // 높은 음의 단단한 해머는 한 표본 사이에도 힘이 크게 바뀌어, 눌린 만큼 물러나는 것까지 함께 푼다
        var force = 0.0
        var low = 0.0
        var high = gap / compliance
        repeat(14) {
            force = (low + high) / 2
            if (stiffness * max(0.0, gap - compliance * force).pow(exponent) > force) low = force else high = force
        }
        hammerSpeed -= force / mass / sampleRate
        return force
    }

    /** 해머가 떨어지면 배음끼리 서로 상관이 없어, 두 표본씩 건너뛰는 식으로 바꾸고 들리지 않는 것은 버린다. */
    private fun letGo() {
        var kept = 0
        for (i in 0 until count) {
            val a = turn[i]
            val b = fade[i]
            val last = now[i] * pull[i]
            val beforeLast = (a * before[i] - now[i]) / b * pull[i]
            val turn2 = a * a - 2 * b
            val cosine = turn2 / (2 * b)
            val back = beforeLast * b
            val size = sqrt(max(0.0, last * last + back * back - 2 * last * back * cosine) / max(1e-12, 1 - cosine * cosine))
            if (size <= INAUDIBLE) continue
            now[kept] = last
            before[kept] = beforeLast
            turn[kept] = turn2
            fade[kept] = b * b
            loss[kept] = loss[i]
            hertz[kept] = hertz[i]
            audible[kept] = min(1e9, ln(size / INAUDIBLE) / loss[i] * rate).toInt()
            kept++
        }
        now.fill(0.0, kept, count)
        before.fill(0.0, kept, count)
        count = kept
        if (isDamped) applyDamper()
    }

    private fun ring(from: Int, to: Int) {
        var i = 0
        while (i < count) {
            if (audible[i] <= 0) {
                forget(i)
            } else {
                audible[i] -= to - from
                i++
            }
        }
        // 소리가 나는 내내 도는 계산이라 배음을 넷씩 묶어 푼다. 남는 자리는 0 이라 더해도 그대로다
        for (k in 0 until count step 4) {
            val turn0 = turn[k]
            val turn1 = turn[k + 1]
            val turn2 = turn[k + 2]
            val turn3 = turn[k + 3]
            val fade0 = fade[k]
            val fade1 = fade[k + 1]
            val fade2 = fade[k + 2]
            val fade3 = fade[k + 3]
            var now0 = now[k]
            var now1 = now[k + 1]
            var now2 = now[k + 2]
            var now3 = now[k + 3]
            var before0 = before[k]
            var before1 = before[k + 1]
            var before2 = before[k + 2]
            var before3 = before[k + 3]
            for (n in from until to) {
                val next0 = turn0 * now0 - fade0 * before0
                val next1 = turn1 * now1 - fade1 * before1
                val next2 = turn2 * now2 - fade2 * before2
                val next3 = turn3 * now3 - fade3 * before3
                before0 = now0
                before1 = now1
                before2 = now2
                before3 = now3
                now0 = next0
                now1 = next1
                now2 = next2
                now3 = next3
                mono[n] += (next0 + next1) + (next2 + next3)
            }
            now[k] = now0
            now[k + 1] = now1
            now[k + 2] = now2
            now[k + 3] = now3
            before[k] = before0
            before[k + 1] = before1
            before[k + 2] = before2
            before[k + 3] = before3
        }
    }

    private fun forget(i: Int) {
        count--
        now[i] = now[count]
        before[i] = before[count]
        turn[i] = turn[count]
        fade[i] = fade[count]
        loss[i] = loss[count]
        hertz[i] = hertz[count]
        audible[i] = audible[count]
        now[count] = 0.0
        before[count] = 0.0
    }

    private companion object {
        const val MAIN_MODES = 80
        const val SLOW_MODES = 24
        const val MAX_MODES = MAIN_MODES + SLOW_MODES
        const val TOP_HERTZ = 9_000.0

        /** 같은 멜로디를 다른 멜로디 악기로 친 것과 크기가 같도록 K 가중(ITU-R BS.1770)으로 쟀다. */
        const val LEVEL = 0.0064

        const val LET_GO_SECONDS = 0.005

        /** 펠트가 긁히는 소리. 해머의 힘에 견준 크기다. */
        const val FELT = 0.1

        /** -100dB. 배음 하나가 이보다 작으면 계산하지 않는다. */
        const val INAUDIBLE = 1e-5

        // 실제 그랜드 피아노의 C1 부터 C7 까지에서 한 옥타브마다 잰 값이다
        /** 줄이 뻣뻣해 배음이 정수배보다 높아지는 정도. */
        val STIFF = doubleArrayOf(2.6e-4, 1.3e-4, 1.2e-4, 3.2e-4, 1.0e-3, 2.5e-3, 6.5e-3)

        /** 처음에 빨리 줄어드는 성분과 늦게까지 남는 여운이 1초에 잦아드는 정도. */
        val FAST = doubleArrayOf(0.5, 0.8, 1.5, 3.2, 5.5, 7.0, 3.0)
        val SLOW = doubleArrayOf(0.15, 0.25, 0.3, 0.4, 0.6, 0.95, 1.2)

        /** 여운이 처음에 빠른 성분보다 몇 dB 작은지. */
        val SLOW_DB = doubleArrayOf(12.0, 13.0, 13.0, 14.0, 17.0, 19.0, 19.0)

        /** 28번 건반부터 반음마다 0.1dB 단위로 고른 크기. 공명판이 음마다 다르게 울리는 것을 조율하듯 맞춘다. */
        val VOICING = intArrayOf(
            61, 60, 44, 52, 68, 43, 56, 79, 56, 55, 64, 82,
            68, 65, 72, 61, 70, 57, 79, 81, 71, 69, 63, 114,
            75, 94, 111, 92, 84, 93, 118, 121, 118, 89, 79, 126,
            74, 106, 113, 115, 80, 124, 137, 127, 131, 103, 84, 95,
            89, 143, 96, 141, 147, 141, 110, 122, 128, 48, 111, 88,
            86, 91, 96, 134, 55, 42, 101, 20, 29, 26, 22, 63,
            106,
        )

        fun voicingOf(pitch: Double): Double {
            val at = (pitch - 28).coerceIn(0.0, VOICING.size - 1.0)
            val low = at.toInt()
            val high = min(low + 1, VOICING.size - 1)
            return 10.0.pow((VOICING[low] + (VOICING[high] - VOICING[low]) * (at - low)) / 200)
        }

        fun onKeyboard(pitch: Double, octaves: DoubleArray): Double {
            val at = ((pitch - 24) / 12).coerceIn(0.0, octaves.size - 1.0)
            val low = min(at.toInt(), octaves.size - 2)
            return octaves[low] * (octaves[low + 1] / octaves[low]).pow(at - low)
        }

        /** 실제 줄과 해머를 잰 C2, C4, C7 의 값을 음높이로 잇는다. */
        fun between(pitch: Double, c2: Double, c4: Double, c7: Double): Double =
            if (pitch < 60) c2 * (c4 / c2).pow((pitch - 36) / 24) else c4 * (c7 / c4).pow((pitch - 60) / 36)

        /** 건반과 배음마다 정해진 -1~1. 같은 건반은 칠 때마다 같은 소리가 나야 한다. */
        fun wobble(key: Int, k: Int, salt: Int): Double {
            var h = key * 73_856_093 xor (k * 19_349_663) xor (salt * 83_492_791)
            h = (h xor (h ushr 13)) * 1_274_126_177
            h = h xor (h ushr 16)
            return ((h and 0xffff) + (h ushr 16 and 0xffff)) / 65_535.0 - 1
        }
    }
}
