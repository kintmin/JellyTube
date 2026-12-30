package com.kintmin.domain.melody_studio.rule

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 손가락으로 뜯는 베이스의 줄 하나. 오래 쓴 줄에 목 쪽 픽업을 쓴 악기의 녹음(Fashionbass, CC0)에 값을 맞췄다. 뜯는 자리와 픽업의
 * 자리는 줄 길이에 견준 브리지에서부터의 거리다.
 */
internal class BassGuitarVoice(sampleRate: Int) : BlockVoice {

    private val rate = sampleRate / 2.0
    private val string = DecayingSines(PARTIALS + SLOW_PARTIALS, rate)
    private val lowNoise = BandNoise.low(sampleRate)
    private val highNoise = BandNoise.high(sampleRate)
    private var seconds = 0.0
    private var bend = 0.0
    private var finger = 0.0
    private var isHeld = false
    private val still = DoubleArray(BlockSynth.BLOCK * 2)
    private val none = DoubleArray(BandNoise.BANDS)
    private val from = DoubleArray(BandNoise.BANDS)
    private val to = DoubleArray(BandNoise.BANDS)

    override val isActive: Boolean get() = string.isRinging

    override fun start(pitch: Double, velocity: Double, seed: Int) {
        string.clear()
        val f0 = 440 * 2.0.pow((pitch - 69) / 12)
        val open = OPEN_STRINGS.lastOrNull { it <= pitch + 0.5 } ?: (OPEN_STRINGS[0] - 5)
        // 짚은 자리가 높을수록 줄이 짧아, 뜯는 자리와 픽업이 줄의 가운데로 다가간다
        val short = min(2.0.pow((pitch - open) / 12), HIGHEST_FRET)
        val stiff = STIFFNESS * short * short
        val push = LEVEL * velocity.pow(1.5)
        val soft = SOFT_HERTZ * (0.45 + 0.55 * velocity)
        val at = min(PLUCK * short, 0.5)
        var energy = 0.0
        for (k in 1..PARTIALS) {
            val hz = k * f0 * sqrt((1 + stiff * k * k) / (1 + stiff))
            if (hz > TOP_HERTZ) break
            var size = sin(k * PI * at) / k * exp(-hz / soft)
            size *= sin(k * PI * NECK_PICKUP * short) + SECOND_PICKUP_GAIN * sin(k * PI * SECOND_PICKUP * short)
            size *= exp(-(k * PI * APERTURE * short).pow(2) / 2)
            val w = hz / TONE_HERTZ
            size *= 1 / sqrt((1 - w * w).pow(2) + (w / TONE_Q).pow(2)) / sqrt(1 + (LOW_HERTZ / hz).pow(4)) * (hz / 300).pow(TILT / 6.02)
            val fast = (FAST_BASE + hz / FAST_HERTZ) * exp(0.35 * wobble(k, open))
            string.add(hz, fast, 0.0, push * size)
            energy += (push * size).pow(2) / 2
            if (k <= SLOW_PARTIALS) {
                val slow = (SLOW_BASE + hz / SLOW_HERTZ) * exp(0.35 * wobble(k, open + 7))
                string.add(hz * (1 + 0.0004 * wobble(k, open + 3)), slow, 0.0, push * size * 10.0.pow(SLOW_DB / 20))
            }
        }
        bend = 2.0.pow(BEND_CENTS * velocity * velocity / 1200) - 1
        finger = sqrt(energy) * 10.0.pow(FINGER_DB / 20)
        lowNoise.start(seed * 69_621)
        highNoise.start(seed * 48_271)
        seconds = 0.0
        fingerAt(0.0, to)
        isHeld = true
    }

    private fun fingerAt(t: Double, out: DoubleArray) {
        for (b in 0 until BandNoise.BANDS) out[b] = finger * FINGER_BANDS[b] * exp(-t / 0.007)
    }

    override fun stop() = string.clear()

    override fun damp() {
        if (!isHeld) return
        isHeld = false
        string.damp(38.0)
    }

    override fun addTo(half: DoubleArray, full: DoubleArray, from: Int, cut: Int?) {
        if (seconds < 0.5) string.bendTo(bend * exp(-seconds / 0.07))
        string.addTo(half, from, cut ?: BlockSynth.BLOCK)
        if (cut != null) {
            damp()
            string.addTo(half, cut, BlockSynth.BLOCK)
        }
        to.copyInto(this.from)
        seconds += (BlockSynth.BLOCK - from) / rate
        fingerAt(seconds, to)
        if (seconds < 0.06) {
            lowNoise.addTo(half, from, none, none, this.from, to, still, none)
            highNoise.addTo(full, from * 2, none, none, this.from, to, still, none)
        }
    }

    companion object {
        /** 끝난 음이 -80dB 까지 잦아드는 시간. */
        const val TAIL_SECONDS = 0.2

        /** 같은 연주에서 8비트 베이스와 귀에 느껴지는 크기(ITU-R BS.1770)가 같다. */
        private const val LEVEL = 0.583

        private const val PARTIALS = 110
        private const val SLOW_PARTIALS = 64
        private const val TOP_HERTZ = 6_000.0

        /** 넷째 줄부터 첫째 줄까지의 개방현(E1, A1, D2, G2). */
        private val OPEN_STRINGS = intArrayOf(28, 33, 38, 43)

        /** 24프렛. 막지 않으면 픽업이 줄 밖으로 나가 높은 음이 사라진다. */
        private const val HIGHEST_FRET = 4.0

        /** 실제 베이스 두 대에서 잰 개방현의 값의 가운데다. */
        private const val STIFFNESS = 7e-5

        private const val PLUCK = 0.080
        private const val NECK_PICKUP = 0.0594
        private const val SECOND_PICKUP = 0.2400
        private const val SECOND_PICKUP_GAIN = 0.21
        private const val APERTURE = 0.0020

        /** 손가락이 둥글어 무뎌지는 높이. 세게 뜯으면 올라간다. */
        private const val SOFT_HERTZ = 2_976.0
        private const val TONE_HERTZ = 4_950.7
        private const val TONE_Q = 0.40
        private const val LOW_HERTZ = 42.0
        private const val TILT = 1.88

        /** 배음은 빨리 잦아드는 것과 작고 느린 여운이 겹친다. */
        private const val FAST_BASE = 0.30
        private const val FAST_HERTZ = 161.2
        private const val SLOW_BASE = 0.05
        private const val SLOW_HERTZ = 605.2
        private const val SLOW_DB = -20.0

        /** 가장 세게 뜯을 때 처음에 높아지는 정도. */
        private const val BEND_CENTS = 30.0

        /** 손끝이 줄을 스치는 소리의 크기와 대역마다의 비율. */
        private const val FINGER_DB = -6.5
        private val FINGER_BANDS = doubleArrayOf(0.5, 0.8, 1.0, 1.0, 0.7, 0.35, 0.12)

        /** 줄과 배음마다 정해진 -1~1. */
        private fun wobble(k: Int, string: Int): Double {
            var h = string * 73_856_093 xor (k * 19_349_663)
            h = (h xor (h ushr 13)) * 1_274_126_177
            h = h xor (h ushr 16)
            return ((h and 0xffff) + (h ushr 16 and 0xffff)) / 65_535.0 - 1
        }
    }
}
