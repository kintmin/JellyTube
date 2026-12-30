package com.kintmin.domain.melody_studio.rule

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 잡음 하나를 여러 대역으로 나눠 대역마다 크기를 달리 움직인다. 일곱 대역 가운데 [bands] 를 맡고, 한 묶음은 [frames] 표본이다.
 * 낮은 대역은 절반의 표본율로도 같은 소리라 따로 둔다.
 */
internal class BandNoise private constructor(rate: Double, private val bands: IntRange, private val frames: Int, private val scale: Double) {

    private val gain = DoubleArray(BANDS)
    private val a1 = DoubleArray(BANDS)
    private val a2 = DoubleArray(BANDS)
    private val y1 = DoubleArray(BANDS)
    private val y2 = DoubleArray(BANDS)
    private val z1 = DoubleArray(BANDS)
    private val z2 = DoubleArray(BANDS)
    private val noise = DoubleArray(frames + 2)
    private var seed = 1

    init {
        for (b in bands) {
            val w = 2 * PI * 480 * 2.0.pow(b * 0.76) / rate
            val alpha = sin(w) / 2.2
            gain[b] = alpha / (1 + alpha)
            a1[b] = 2 * cos(w) / (1 + alpha)
            a2[b] = (1 - alpha) / (1 + alpha)
        }
    }

    fun start(seed: Int) {
        this.seed = seed or 1
        y1.fill(0.0)
        y2.fill(0.0)
        z1.fill(0.0)
        z2.fill(0.0)
        noise.fill(0.0)
    }

    /**
     * 묶음의 [begin] 부터 끝까지, 대역마다 처음 크기에서 나중 크기로 고르게 옮겨 가며 더한다. [tapFrom] 과 [tapTo] 는 그대로 내는
     * 소리, [from] 과 [to] 는 표본마다의 오르내림 [swing] 을 [depth] 만큼 따르는 소리의 크기다.
     */
    fun addTo(
        out: DoubleArray,
        begin: Int,
        tapFrom: DoubleArray,
        tapTo: DoubleArray,
        from: DoubleArray,
        to: DoubleArray,
        swing: DoubleArray,
        depth: DoubleArray,
    ) {
        var loudest = 0.0
        for (b in bands) loudest = max(loudest, max(max(tapFrom[b], tapTo[b]), max(from[b], to[b])))
        if (loudest < SILENT) return
        val length = frames - begin
        noise[begin] = noise[frames]
        noise[begin + 1] = noise[frames + 1]
        for (i in begin until frames) {
            seed = seed * 1_103_515_245 + 12_345
            noise[i + 2] = (seed shr 8) / 8_388_608.0 * scale
        }
        for (b in bands) {
            if (max(max(tapFrom[b], tapTo[b]), max(from[b], to[b])) < SILENT) continue
            val g = gain[b]; val c1 = a1[b]; val c2 = a2[b]; val deep = depth[b]
            var p1 = y1[b]; var p2 = y2[b]; var q1 = z1[b]; var q2 = z2[b]
            var tap = tapFrom[b]; val tapStep = (tapTo[b] - tap) / length
            var level = from[b]; val step = (to[b] - level) / length
            for (i in begin until frames) {
                // 같은 필터를 두 번 거쳐야 이웃 대역으로 새지 않는다
                val y = g * (noise[i + 2] - noise[i]) + c1 * p1 - c2 * p2
                val z = g * (y - p2) + c1 * q1 - c2 * q2
                p2 = p1
                p1 = y
                q2 = q1
                q1 = z
                out[i] += z * (tap + level * (1 + deep * swing[i]))
                tap += tapStep
                level += step
            }
            y1[b] = p1
            y2[b] = p2
            z1[b] = q1
            z2[b] = q2
        }
    }

    companion object {
        const val BANDS = 7

        /** -94dB. 대역 하나가 이보다 작으면 계산하지 않는다. */
        const val SILENT = 2e-5

        /** 3kHz 아래의 네 대역. 같은 난수라도 표본율이 절반이면 1Hz 에 담기는 양이 두 배라 줄인다. */
        fun low(sampleRate: Int) = BandNoise(sampleRate / 2.0, 0..3, BlockSynth.BLOCK, sqrt(0.5))
        fun high(sampleRate: Int) = BandNoise(sampleRate.toDouble(), 4..6, BlockSynth.BLOCK * 2, 1.0)
    }
}
