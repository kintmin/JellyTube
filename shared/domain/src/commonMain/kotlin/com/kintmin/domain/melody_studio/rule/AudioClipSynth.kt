package com.kintmin.domain.melody_studio.rule

import com.kintmin.domain.audio_edit.model.AudioEditPart
import com.kintmin.domain.audio_edit.model.AudioEditTimeline
import com.kintmin.domain.melody_studio.port.MelodyPcm
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

/** 음원 레이어 하나를 앞에서부터 이어서 소리로 만든다. 한 스레드에서만 쓴다. */
internal class AudioClipSynth(
    timeline: AudioEditTimeline,
    private val sampleRate: Int,
    private val pcmOf: () -> MelodyPcm?,
) {
    private class Clip(val startFrame: Long, val endFrame: Long, val sourceStartMs: Long)

    private val clips = buildList {
        var positionMs = 0L
        for (part in timeline.toParts()) {
            val endMs = positionMs + part.durationMs
            if (part is AudioEditPart.Audio) add(Clip(frameOf(positionMs), frameOf(endMs), part.startMs))
            positionMs = endMs
        }
    }

    val lengthFrames: Long = if (clips.isEmpty()) 0 else frameOf(timeline.endMs)

    private var frame = 0L
    private var source = FloatArray(0)
    private var kernel: SincKernel? = null

    fun seekTo(targetFrame: Long) {
        frame = targetFrame
    }

    /** 좌우를 번갈아 담은 [out] 에 [volume] 을 곱해 더한다. 음원이 아직 없으면 자리만 지나간다. */
    fun addTo(out: FloatArray, frameCount: Int, volume: Float) {
        val endFrame = frame + frameCount
        pcmOf()?.let { pcm ->
            for (clip in clips) {
                val from = maxOf(frame, clip.startFrame)
                val to = minOf(endFrame, clip.endFrame)
                if (from < to) addClip(pcm, clip, from, (to - from).toInt(), out, (from - frame).toInt(), volume)
            }
        }
        frame = endFrame
    }

    private fun addClip(pcm: MelodyPcm, clip: Clip, from: Long, count: Int, out: FloatArray, outOffset: Int, volume: Float) {
        val step = pcm.sampleRate.toDouble() / sampleRate
        val kernel = kernel?.takeIf { it.step == step } ?: SincKernel(step).also { kernel = it }
        val start = clip.sourceStartMs * pcm.sampleRate / 1000.0 + (from - clip.startFrame) * step
        val firstFrame = floor(start).toLong() - SincKernel.LEFT
        val sourceFrames = ceil(count * step).toInt() + SincKernel.TAPS + 1
        if (source.size < sourceFrames * 2) source = FloatArray(sourceFrames * 2)
        pcm.read(firstFrame, source, sourceFrames)

        for (i in 0 until count) {
            val position = start - firstFrame + i * step
            val base = position.toInt()
            val weights = kernel.weightsAt(position - base)
            var left = 0f
            var right = 0f
            var at = (base - SincKernel.LEFT) * 2
            for (weight in weights) {
                left += source[at] * weight
                right += source[at + 1] * weight
                at += 2
            }
            out[(outOffset + i) * 2] += left * volume
            out[(outOffset + i) * 2 + 1] += right * volume
        }
    }

    private fun frameOf(ms: Long): Long = ms * sampleRate / 1000
}

/** 샘플레이트를 바꿀 때 쓰는 창 씌운 sinc. 두 점을 직선으로 이으면 44.1kHz 음원의 고음이 깎인다. */
private class SincKernel(val step: Double) {

    /** 출력이 담지 못하는 높은 소리는 접혀 돌아오므로 그 위를 깎는다. */
    private val cutoff = minOf(1.0, 1 / step)

    private val table = Array(PHASES + 1) { phase ->
        val raw = DoubleArray(TAPS) { tap ->
            val x = tap - LEFT - phase.toDouble() / PHASES
            sinc(x * cutoff) * (0.5 + 0.5 * cos(PI * x / (TAPS / 2)))
        }
        val sum = raw.sum()
        FloatArray(TAPS) { (raw[it] / sum).toFloat() }
    }

    fun weightsAt(fraction: Double): FloatArray = table[(fraction * PHASES).roundToInt()]

    private fun sinc(x: Double): Double = if (x == 0.0) 1.0 else sin(PI * x) / (PI * x)

    companion object {
        const val TAPS = 16
        const val LEFT = TAPS / 2 - 1
        private const val PHASES = 512
    }
}
