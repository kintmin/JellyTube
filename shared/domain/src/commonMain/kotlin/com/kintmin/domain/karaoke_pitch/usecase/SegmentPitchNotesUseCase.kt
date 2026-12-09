package com.kintmin.domain.karaoke_pitch.usecase

import com.kintmin.domain.karaoke_pitch.model.PitchNote
import com.kintmin.domain.karaoke_pitch.model.PitchTrack
import kotlin.math.abs
import kotlin.math.log2
import kotlin.math.roundToInt

/**
 * 프레임마다의 음정을 반음 단위 음표로 끊는다.
 * 비브라토가 반음 경계에 걸려도 쪼개지지 않게, 지금 음에서 [HYSTERESIS] 반음 넘게
 * [MIN_CHANGE_MS] 동안 벗어나야 다음 음으로 넘어간다.
 */
class SegmentPitchNotesUseCase {

    operator fun invoke(track: PitchTrack): List<PitchNote> {
        val hop = track.hopMs
        val midi = DoubleArray(track.f0Hz.size) { toMidi(track.f0Hz[it]) }
        val change = maxOf(1, MIN_CHANGE_MS / hop)
        val raw = mutableListOf<IntArray>() // [start, end, midi] 프레임 단위
        var current: Int? = null
        var start = 0
        var away = 0
        for (i in 0..midi.size) {
            val v = if (i < midi.size) midi[i] else Double.NaN
            if (v.isNaN()) {
                current?.let { raw += intArrayOf(start, i, it) }
                current = null
                away = 0
                continue
            }
            val note = current
            if (note == null) {
                current = v.roundToInt()
                start = i
                away = 0
            } else if (abs(v - note) > HYSTERESIS) {
                away++
                if (away >= change) {
                    val cut = i - away + 1
                    raw += intArrayOf(start, cut, note)
                    current = median(midi, cut, i + 1).roundToInt()
                    start = cut
                    away = 0
                }
            } else {
                away = 0
            }
        }
        val merged = mutableListOf<IntArray>()
        for (n in raw) {
            val last = merged.lastOrNull()
            if (last != null && last[2] == n[2] && (n[0] - last[1]) * hop <= GAP_FILL_MS) {
                last[1] = n[1]
            } else {
                merged += n.copyOf()
            }
        }
        return merged
            .filter { (it[1] - it[0]) * hop >= MIN_NOTE_MS }
            .map { PitchNote(startMs = it[0].toLong() * hop, endMs = it[1].toLong() * hop, midi = it[2]) }
    }

    private fun toMidi(hz: Float): Double {
        if (hz <= 0f) return Double.NaN
        val m = 69 + 12 * log2(hz / 440.0)
        return if (m < LOWEST_VOICE_MIDI || m > HIGHEST_VOICE_MIDI) Double.NaN else m
    }

    private fun median(values: DoubleArray, from: Int, to: Int): Double {
        val sorted = (from until to).map { values[it] }.filterNot { it.isNaN() }.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[mid] else (sorted[mid - 1] + sorted[mid]) / 2
    }

    private companion object {
        const val HYSTERESIS = 0.7
        const val MIN_CHANGE_MS = 80
        const val MIN_NOTE_MS = 120

        /** 이보다 짧은 무성 틈은 같은 음이면 잇는다. */
        const val GAP_FILL_MS = 50

        /** A1~D6 밖은 목소리가 아니다. */
        const val LOWEST_VOICE_MIDI = 33.0
        const val HIGHEST_VOICE_MIDI = 86.0
    }
}
