package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.audio_edit.model.AudioEditTimeline
import com.kintmin.domain.ear_training.model.Sea
import com.kintmin.domain.melody_studio.model.MelodyAudioLayer
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.port.MelodyPcm
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin

/**
 * 방울의 첫 높이(Hz)와, 높이가 미끄러져 오르는 시간(초). 깊은 바다의 생물일수록 큰 방울을 삼킨다. 실제 방울이 지름 4mm 에서 1,600Hz,
 * 15mm 에서 430Hz 쯤으로 울리는 것에 맞춘 값이다.
 */
private val Sea.bubble: Pair<Double, Double>
    get() = when (this) {
        Sea.SHALLOW -> 1_500.0 to .05
        Sea.COAST -> 1_050.0 to .065
        Sea.OPEN -> 700.0 to .085
        Sea.DEEP -> 430.0 to .12
    }

private const val SLIDE = 1.7
private const val ATTACK_SECONDS = .004

/** 높이가 다 오른 뒤에도 잠깐 남는 꼬리까지의 길이. 오르는 시간에 곱한다. */
private const val RING_RATIO = 1.6

/** 이만큼까지 줄면 들리지 않는다. */
private const val SILENCE = 1e-4

/** 방울마다 높이를 조금씩 달리한다. 같으면 기계음으로 들린다. */
private const val PITCH_SPREAD = .12
private const val GOLDEN_RATIO = .618

/** 공기방울을 [times] 초마다 하나씩 삼키는 소리. 높이가 미끄러져 오르며 곧 사라진다. 가장 큰 소리가 [peak] 다. */
internal class BubblePcm(times: List<Float>, sea: Sea, private val peak: Double) : MelodyPcm {

    override val sampleRate: Int = 48_000

    private val samples: FloatArray

    init {
        val (hertz, slide) = sea.bubble
        val length = slide * RING_RATIO
        samples = FloatArray(((times.last() + length) * sampleRate).toInt())
        times.forEachIndexed { index, at ->
            val start = (at * sampleRate).toInt()
            val first = hertz * (1 + PITCH_SPREAD * ((index * GOLDEN_RATIO).mod(1.0) - .5))
            for (i in start until samples.size) {
                val seconds = (i - start) / sampleRate.toDouble()
                if (seconds >= length) break
                samples[i] += (loudnessAt(seconds, length) * sin(2 * PI * cyclesAt(seconds, first, slide))).toFloat()
            }
        }
    }

    override val durationMs: Long = samples.size * 1000L / sampleRate

    /** 첫 높이 [first] 에서 [slide] 초 동안 [SLIDE] 배로 오를 때, [seconds] 까지 떨린 횟수. */
    private fun cyclesAt(seconds: Double, first: Double, slide: Double): Double {
        val sliding = minOf(seconds, slide)
        return first * slide / ln(SLIDE) * (SLIDE.pow(sliding / slide) - 1) + first * SLIDE * (seconds - sliding)
    }

    private fun loudnessAt(seconds: Double, length: Double): Double =
        if (seconds < ATTACK_SECONDS) peak * seconds / ATTACK_SECONDS
        else peak * exp(ln(SILENCE) * (seconds - ATTACK_SECONDS) / (length - ATTACK_SECONDS))

    override fun read(startFrame: Long, out: FloatArray, frameCount: Int) {
        for (i in 0 until frameCount) {
            val sample = samples.getOrElse((startFrame + i).toInt()) { 0f }
            out[i * 2] = sample
            out[i * 2 + 1] = sample
        }
    }
}

/** 악보에 얹는 방울 소리. 한 악보에 계산한 소리가 하나뿐이라 [MelodyMaterial] 의 값은 쓰이지 않는다. */
internal fun BubblePcm.toLayer() =
    MelodyAudioLayer(material = MelodyMaterial.CopiedAudio(fileNameWithExt = "", title = ""), timeline = AudioEditTimeline.initial(durationMs))
