package com.kintmin.presentation.port.playback

import com.kintmin.domain.karaoke_pitch.model.PitchNote
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * 음표를 원곡에 겹쳐 들려줄 소리. 사인파는 원곡에 묻혀 배음을 섞는다.
 * 위상을 음표 시작에서 재므로 어느 위치에서 시작해도 같은 소리가 난다.
 */
class GuideTone(notes: List<PitchNote>, private val sampleRate: Int) {

    private val notes = notes.sortedBy { it.startMs }

    /** [startFrame] 부터 [frameCount] 프레임을 [out] 에 덮어쓴다. 음표가 없는 자리는 0 이다. */
    fun render(startFrame: Long, out: FloatArray, frameCount: Int) {
        var index = firstEndingAfter(startFrame * 1000.0 / sampleRate)
        for (i in 0 until frameCount) {
            val seconds = (startFrame + i).toDouble() / sampleRate
            while (index < notes.size && notes[index].endMs / 1000.0 <= seconds) index++
            val note = notes.getOrNull(index)
            out[i] = if (note == null || note.startMs / 1000.0 > seconds) 0f else sample(note, seconds)
        }
    }

    private fun sample(note: PitchNote, seconds: Double): Float {
        val t = seconds - note.startMs / 1000.0
        val left = note.endMs / 1000.0 - seconds
        val envelope = min(1.0, min(t / ATTACK_SECONDS, left / RELEASE_SECONDS))
        val phase = 2 * PI * frequency(note.midi) * t
        val tone = sin(phase) + sin(2 * phase) / 2 + sin(3 * phase) / 3
        return (AMPLITUDE * tone * envelope).toFloat()
    }

    private fun firstEndingAfter(ms: Double): Int {
        var low = 0
        var high = notes.size
        while (low < high) {
            val mid = (low + high) / 2
            if (notes[mid].endMs <= ms) low = mid + 1 else high = mid
        }
        return low
    }

    companion object {
        /** 배음 셋을 더한 꼭짓점이 약 1.8 이라 원곡과 더해도 잘 넘치지 않는 크기로 줄인다. */
        const val AMPLITUDE = 0.18

        /** [AMPLITUDE] 0.18 은 마스터링된 원곡에 묻힌다. 볼륨 최대에서 진폭 약 0.72 까지 올린다. */
        const val GUIDE_MAX_GAIN = 4f

        /** 소리를 갑자기 켜고 끄면 음 경계마다 틱 소리가 난다. */
        const val ATTACK_SECONDS = 0.01
        const val RELEASE_SECONDS = 0.02

        fun frequency(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)
    }
}
