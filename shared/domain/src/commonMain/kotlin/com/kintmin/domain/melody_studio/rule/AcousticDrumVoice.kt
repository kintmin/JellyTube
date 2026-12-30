package com.kintmin.domain.melody_studio.rule

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/** 북을 한 번 친 소리. 막은 잦아드는 사인파로, 채가 긁는 소리와 스네어 줄은 잡음으로 낸다. */
internal class AcousticDrumVoice(sampleRate: Int) : BlockVoice {

    private val rate = sampleRate / 2.0
    private val head = DecayingSines(PARTIALS, rate)
    private val lowNoise = BandNoise.low(sampleRate)
    private val highNoise = BandNoise.high(sampleRate)
    private var drum = ACOUSTIC_KICK
    private var size = 0.0
    private var tapPush = 0.0
    private var rattlePush = 0.0
    private var seconds = 0.0
    private var swing = 0.0
    private var last = 0.0

    private val low = DoubleArray(BlockSynth.BLOCK)
    private val swings = DoubleArray(BlockSynth.BLOCK * 2)
    private val halfSwings = DoubleArray(BlockSynth.BLOCK)
    private val tapFrom = DoubleArray(BandNoise.BANDS)
    private val tapTo = DoubleArray(BandNoise.BANDS)
    private val from = DoubleArray(BandNoise.BANDS)
    private val to = DoubleArray(BandNoise.BANDS)

    override var isActive = false
        private set

    /** [seed] 가 다르면 칠 때마다 조금씩 다른 소리가 난다. */
    override fun start(pitch: Double, velocity: Double, seed: Int) {
        drum = acousticDrumOf(pitch.roundToInt()) ?: return
        val measured = drum.measured
        size = velocity.pow(1.7)
        val push = size * drum.level
        tapPush = size.pow(drum.tapGrowth) * drum.level
        rattlePush = size.pow(drum.rattleGrowth) * drum.level
        seconds = 0.0
        swing = 1e-4
        last = 0.0
        head.clear()
        var luck = seed * 48_271 or 1
        for (i in measured.hertz.indices) {
            val hz = measured.hertz[i]
            if (!drum.isCoupled || i == 0) luck = luck * 1_103_515_245 + 12_345
            val chance = (luck shr 8) / 8_388_608.0
            val vary = if (drum.isCoupled) 1 + 0.07 * sin(4 * ln(hz) + PI * chance) else 1 + 0.10 * chance
            val sigma = measured.loss[i] / drum.ring(hz)
            val gain = push * vary * 10.0.pow(drum.body(hz) / 20) * exp(sigma * measured.contactSeconds)
            // 채가 떨어진 순간의 위상을 닿기 시작한 때로 되감는다
            val turn = 2 * PI * hz * measured.contactSeconds
            val c = measured.cosine[i]
            val s = measured.sine[i]
            head.add(hz, sigma, gain * (c * cos(turn) - s * sin(turn)), gain * (s * cos(turn) + c * sin(turn)))
        }
        lowNoise.start(seed * 69_621)
        highNoise.start(seed * 48_271)
        levelsAt(0.0, tapTo, to)
        isActive = true
    }

    private fun levelsAt(t: Double, tap: DoubleArray, rattle: DoubleArray) {
        val measured = drum.measured
        for (b in 0 until BandNoise.BANDS) {
            tap[b] = tapPush * measured.tap[b] * 10.0.pow(drum.tapTone[b] / 20) * exp(-t / measured.tapDecay[b])
            rattle[b] = rattlePush * measured.rattle[b] * 10.0.pow(drum.rattleTone[b] / 20) *
                (1 - exp(-t / measured.rattleRise[b])) * exp(-t / (measured.rattleDecay[b] * drum.rattleLength))
        }
    }

    override fun stop() {
        isActive = false
    }

    /** 드럼은 친 뒤 스스로 잦아들어 음 길이를 따르지 않는다. */
    override fun damp() = Unit

    override fun addTo(half: DoubleArray, full: DoubleArray, from: Int, cut: Int?) {
        low.fill(0.0)
        if (drum.bend > 0) head.bendTo(drum.bend * size * exp(-seconds / drum.bendSeconds))
        head.addTo(low, from, BlockSynth.BLOCK)
        val contact = drum.measured.contactSeconds
        for (n in from until BlockSynth.BLOCK) {
            val t = seconds + (n - from) / rate
            if (t < contact) sin(t / contact * PI / 2).let { low[n] *= it * it }
            half[n] += low[n]
            // 막이 줄 쪽으로 밀릴 때마다 줄이 부딪친다
            swing += (abs(low[n]) - swing) * 0.004
            val hit = max(0.0, low[n] / (swing * 1.6 + 1e-9))
            val open = min(hit, 2.2) - 0.62
            swings[n * 2] = (last + open) / 2
            swings[n * 2 + 1] = open
            halfSwings[n] = open
            last = open
        }
        tapTo.copyInto(tapFrom)
        to.copyInto(this.from)
        seconds += (BlockSynth.BLOCK - from) / rate
        levelsAt(seconds, tapTo, to)
        lowNoise.addTo(half, from, tapFrom, tapTo, this.from, to, halfSwings, drum.buzz)
        highNoise.addTo(full, from * 2, tapFrom, tapTo, this.from, to, swings, drum.buzz)
        if (!head.isRinging && to.all { it < BandNoise.SILENT }) isActive = false
    }

    companion object {
        /** 킥이 -80dB 까지 잦아드는 시간. */
        const val TAIL_SECONDS = 1.5

        private const val PARTIALS = 40
    }
}
