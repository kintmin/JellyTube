package com.kintmin.domain.melody_studio.rule

import com.kintmin.domain.melody_studio.model.ChipPatch
import com.kintmin.domain.melody_studio.model.ChipWaveform
import com.kintmin.domain.melody_studio.model.MelodyNote
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/** 한 번에 한 음을 내는 패미컴(2A03) 흉내. [next] 는 오디오 스레드가 부르므로 할당하지 않는다. */
internal class ChipVoice(private val patch: ChipPatch, private val sampleRate: Int) {

    private enum class Stage { OFF, ATTACK, DECAY, RELEASE }

    private val isDrum = patch.waveform == ChipWaveform.DRUM_KIT
    private val attackStep = if (patch.attackMs > 0) step(patch.attackMs) else 1.0
    private val decayStep = step(patch.decayMs)
    private val releaseStep = step(patch.releaseMs)
    private val sustainLevel = patch.sustain / VOLUME_STEPS

    private var stage = Stage.OFF
    private var pitch = 0.0
    private var velocity = 0.0
    private var baseFrequency = 0.0
    var age = 0L
        private set
    private var envelope = 0.0
    private var phase = 0.0
    private var shiftRegister = 1
    private var noiseClock = 0.0

    val isActive: Boolean get() = stage != Stage.OFF

    fun reset() {
        stage = Stage.OFF
        shiftRegister = 1
        noiseClock = 0.0
    }

    fun noteOn(pitch: Double, velocity: Int) {
        this.pitch = pitch
        this.velocity = velocity / MelodyNote.MAX_VELOCITY.toDouble()
        baseFrequency = frequency(pitch)
        age = 0
        phase = 0.0
        envelope = if (patch.attackMs > 0) 0.0 else 1.0
        stage = if (patch.attackMs > 0) Stage.ATTACK else Stage.DECAY
    }

    /** 드럼은 친 뒤 스스로 잦아들어 음 길이를 따르지 않는다. */
    fun noteOff() {
        if (isActive && !isDrum) stage = Stage.RELEASE
    }

    fun next(): Double {
        if (!isActive) return 0.0
        val seconds = age.toDouble() / sampleRate
        val sample = if (isDrum) drum(seconds) else tone(seconds)
        age++
        return sample
    }

    private fun tone(seconds: Double): Double {
        advanceEnvelope()
        val frequency = vibrato(seconds)
        val delta = min(frequency / sampleRate, 0.5)
        val sample = when (patch.waveform) {
            ChipWaveform.PULSE_12 -> pulse(0.125, delta)
            ChipWaveform.PULSE_25 -> pulse(0.25, delta)
            ChipWaveform.PULSE_50 -> pulse(0.5, delta)
            ChipWaveform.TRIANGLE -> triangle(phase)
            ChipWaveform.NOISE_METALLIC -> noise(frequency * 16, METALLIC_TAP)
            ChipWaveform.NOISE, ChipWaveform.DRUM_KIT -> noise(frequency * 16, NOISE_TAP)
        }
        phase = fraction(phase + delta)
        return sample * quantize(envelope * velocity)
    }

    private fun advanceEnvelope() {
        when (stage) {
            Stage.ATTACK -> {
                envelope += attackStep
                if (envelope >= 1) {
                    envelope = 1.0
                    stage = Stage.DECAY
                }
            }
            Stage.DECAY -> if (envelope > sustainLevel) envelope = max(sustainLevel, envelope - decayStep)
            Stage.RELEASE -> {
                envelope -= releaseStep
                if (envelope <= 0) {
                    envelope = 0.0
                    stage = Stage.OFF
                }
            }
            Stage.OFF -> Unit
        }
    }

    private fun vibrato(seconds: Double): Double {
        val elapsed = seconds - patch.vibratoDelayMs / 1000.0
        if (patch.vibratoCents == 0 || elapsed <= 0) return baseFrequency
        val depth = patch.vibratoCents / 100.0 * min(elapsed / VIBRATO_FADE_SECONDS, 1.0)
        return frequency(pitch + depth * sin(2 * PI * patch.vibratoHz * elapsed))
    }

    private fun drum(t: Double): Double = when (pitch.toInt()) {
        35, 36 -> {
            endAfter(t, 0.45)
            sweptTriangle(50 + 190 * exp(-t / 0.022)) * decay(1.0, t, 0.13) +
                noise(200_000.0, NOISE_TAP) * decay(0.5, t, 0.004)
        }
        37, 38, 40 -> {
            endAfter(t, 0.5)
            noise(30_000.0, NOISE_TAP) * decay(0.75, t, 0.10) +
                sweptTriangle(165 + 120 * exp(-t / 0.015)) * decay(0.6, t, 0.045)
        }
        42, 44 -> {
            endAfter(t, 0.12)
            noise(400_000.0, NOISE_TAP) * decay(0.45, t, 0.02)
        }
        46 -> {
            endAfter(t, 0.8)
            noise(400_000.0, NOISE_TAP) * decay(0.4, t, 0.16)
        }
        49, 51, 52, 55, 57 -> {
            endAfter(t, LONGEST_DRUM_SECONDS)
            noise(90_000.0, NOISE_TAP) * decay(0.55, t, 0.6)
        }
        else -> {
            endAfter(t, 0.6)
            sweptTriangle(baseFrequency / 4 * (1 + 0.8 * exp(-t / 0.03))) * decay(1.0, t, 0.18)
        }
    }

    private fun endAfter(t: Double, seconds: Double) {
        if (t > seconds) stage = Stage.OFF
    }

    private fun decay(level: Double, t: Double, seconds: Double) = quantize(level * exp(-t / seconds) * velocity)

    private fun sweptTriangle(frequency: Double): Double {
        phase = fraction(phase + frequency / sampleRate)
        return triangle(phase)
    }

    private fun pulse(duty: Double, delta: Double): Double =
        (if (phase < duty) 1.0 else -1.0) +
            polyBlep(phase, delta) - polyBlep(fraction(phase + 1 - duty), delta) -
            (2 * duty - 1)

    /** 파형이 꺾이는 자리를 다듬어 높은 음에서 나는 잡음을 줄인다. */
    private fun polyBlep(x: Double, delta: Double): Double = when {
        x < delta -> (x / delta).let { it + it - it * it - 1 }
        x > 1 - delta -> ((x - 1) / delta).let { it * it + it + it + 1 }
        else -> 0.0
    }

    private fun triangle(phase: Double): Double {
        val step = floor(phase * 32).toInt()
        return (if (step < 16) 15 - step else step - 16) / 7.5 - 1
    }

    private fun noise(rate: Double, tap: Int): Double {
        noiseClock += rate / sampleRate
        while (noiseClock >= 1) {
            val feedback = (shiftRegister and 1) xor ((shiftRegister shr tap) and 1)
            shiftRegister = (shiftRegister shr 1) or (feedback shl 14)
            noiseClock -= 1
        }
        return if (shiftRegister and 1 == 1) -1.0 else 1.0
    }

    private fun step(ms: Int) = 1 / (ms * 0.001 * sampleRate)

    companion object {
        const val LONGEST_DRUM_SECONDS = 2.5

        /** 2A03 의 볼륨은 4비트다. */
        private const val VOLUME_STEPS = 15.0
        private const val VIBRATO_FADE_SECONDS = 0.2

        /** 2A03 노이즈 채널의 일반·짧은 주기 모드가 되먹임에 쓰는 비트다. */
        private const val NOISE_TAP = 1
        private const val METALLIC_TAP = 6

        private fun quantize(level: Double) = floor(level * VOLUME_STEPS + 0.5) / VOLUME_STEPS

        private fun fraction(x: Double) = x - floor(x)

        private fun frequency(pitch: Double) = 440 * 2.0.pow((pitch - 69) / 12)
    }
}
