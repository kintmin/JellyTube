package com.kintmin.domain.melody_studio.rule

import com.kintmin.domain.melody_studio.model.ChipPatch
import com.kintmin.domain.melody_studio.model.ChipWaveform
import com.kintmin.domain.melody_studio.model.MelodyNote
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** 음표 레이어 하나를 앞에서부터 이어서 소리로 만든다. 한 스레드에서만 쓴다. */
internal class ChipSynth(
    patch: ChipPatch,
    notes: List<MelodyNote>,
    bpm: Double,
    private val sampleRate: Int,
) {
    private class TimedNote(val startFrame: Long, val endFrame: Long, val midi: Int, val velocity: Int)

    private val notes = notes
        .map { TimedNote(tickToFrame(it.startTick, bpm, sampleRate), tickToFrame(it.endTick, bpm, sampleRate), it.midi, it.velocity) }
        .sortedBy { it.startFrame }

    private val voices = Array(VOICE_COUNT) { ChipVoice(patch, sampleRate) }
    private val voiceNotes = arrayOfNulls<TimedNote>(VOICE_COUNT)

    private val tailFrames = (sampleRate *
        if (patch.waveform == ChipWaveform.DRUM_KIT) ChipVoice.LONGEST_DRUM_SECONDS else patch.releaseMs / 1000.0).toLong()

    val lengthFrames: Long = this.notes.maxOfOrNull { it.endFrame + tailFrames } ?: 0L

    private val gain = 10.0.pow(patch.gainDb / 20) * OUTPUT_LEVEL * sqrt(2.0)
    private val leftGain = gain * cos((patch.pan + 100) / 400.0 * PI)
    private val rightGain = gain * sin((patch.pan + 100) / 400.0 * PI)

    /** 2A03 출력단의 대역. */
    private val highPass = exp(-2 * PI * 37 / sampleRate)
    private val lowPass = exp(-2 * PI * 14_000 / sampleRate)

    private var frame = 0L
    private var nextNote = 0
    private var highPassInput = 0.0
    private var highPassOutput = 0.0
    private var lowPassOutput = 0.0

    /** 옮긴 자리에서 이미 울리고 있을 음까지 되짚어 만들고, 그 앞의 소리는 버린다. */
    fun seekTo(targetFrame: Long) {
        for (i in voices.indices) {
            voices[i].reset()
            voiceNotes[i] = null
        }
        highPassInput = 0.0
        highPassOutput = 0.0
        lowPassOutput = 0.0
        val firstSounding = notes.indexOfFirst { it.endFrame + tailFrames > targetFrame }
        nextNote = if (firstSounding < 0) notes.size else firstSounding
        frame = minOf(targetFrame, notes.getOrNull(nextNote)?.startFrame ?: targetFrame)
        while (frame < targetFrame) nextSample()
    }

    /** 좌우를 번갈아 담은 [out] 에 [volume] 을 곱해 더한다. */
    fun addTo(out: FloatArray, frameCount: Int, volume: Float) {
        for (i in 0 until frameCount) {
            val sample = nextSample() * volume
            out[i * 2] += (sample * leftGain).toFloat()
            out[i * 2 + 1] += (sample * rightGain).toFloat()
        }
    }

    /** 악보와 따로 [midi] 를 울린다. 울리던 음은 놓는다. null 이면 놓기만 한다. */
    fun hold(midi: Int?) {
        for (voice in voices) voice.noteOff()
        if (midi != null) voices[freeVoice()].noteOn(midi, MelodyNote.DEFAULT_VELOCITY)
    }

    val isSilent: Boolean get() = voices.none { it.isActive }

    private fun nextSample(): Double {
        // 같은 높이가 바로 이어질 때 새 음을 끄지 않도록 끝나는 음을 먼저 처리한다.
        for (i in voices.indices) {
            val note = voiceNotes[i] ?: continue
            if (note.endFrame <= frame) {
                voices[i].noteOff()
                voiceNotes[i] = null
            }
        }
        while (nextNote < notes.size && notes[nextNote].startFrame <= frame) {
            val note = notes[nextNote++]
            val voice = freeVoice()
            voices[voice].noteOn(note.midi, note.velocity)
            voiceNotes[voice] = note
        }
        var mix = 0.0
        for (voice in voices) mix += voice.next()
        frame++

        highPassOutput = highPass * (highPassOutput + mix - highPassInput)
        highPassInput = mix
        lowPassOutput = highPassOutput + lowPass * (lowPassOutput - highPassOutput)
        return lowPassOutput
    }

    /** 빈 자리가 없으면 가장 먼저 시작한 음을 끊는다. */
    private fun freeVoice(): Int {
        var oldest = 0
        for (i in voices.indices) {
            if (!voices[i].isActive) return i
            if (voices[i].age > voices[oldest].age) oldest = i
        }
        return oldest
    }

    companion object {
        internal const val VOICE_COUNT = 8

        /** 멜로디·아르페지오·베이스·드럼을 겹친 꼭짓점이 약 1 이 되는 크기다. */
        private const val OUTPUT_LEVEL = 0.3
    }
}

internal fun tickToFrame(tick: Int, bpm: Double, sampleRate: Int): Long =
    (tick * 60.0 * sampleRate / (bpm * MelodyNote.TICKS_PER_BEAT)).toLong()
