package com.kintmin.domain.pitch.usecase

import com.kintmin.domain.pitch.model.VocalNote
import kotlin.math.abs
import kotlin.math.log2
import kotlin.math.roundToInt
import kotlin.math.sign

/**
 * 프레임별 보컬 음정(Hz, 0 은 무성)을 노래방 막대로 바꾼다.
 *
 * 1. 반주에 끌려 한 옥타브 튄 곳을 접는다.
 * 2. 비브라토가 반음 경계에 걸려도 쪼개지지 않게, 지금 음에서 [HYSTERESIS] 반음 넘게
 *    [MIN_CHANGE_MS] 동안 벗어나야 다음 음으로 넘어간다.
 */
class ExtractVocalNotesUseCase {

    operator fun invoke(f0Hz: FloatArray, hopMs: Int, offsetMs: Int = 0): List<VocalNote> {
        val midi = DoubleArray(f0Hz.size) { i ->
            val hz = f0Hz[i]
            if (hz > 0f) 69 + 12 * log2(hz / 440.0) else Double.NaN
        }
        foldOctaveJumps(midi, hopMs)
        for (i in midi.indices) {
            if (midi[i] < MIN_MIDI || midi[i] > MAX_MIDI) midi[i] = Double.NaN
        }
        return segment(midi, hopMs).map { (start, end, note) ->
            VocalNote(start.toLong() * hopMs + offsetMs, end.toLong() * hopMs + offsetMs, note)
        }
    }

    private fun voicedRuns(midi: DoubleArray): List<IntRange> {
        val runs = mutableListOf<IntRange>()
        var start = -1
        for (i in 0..midi.size) {
            val voiced = i < midi.size && !midi[i].isNaN()
            if (voiced && start < 0) start = i
            if (!voiced && start >= 0) {
                runs += start until i
                start = -1
            }
        }
        return runs
    }

    private fun foldOctaveJumps(midi: DoubleArray, hopMs: Int) {
        val runs = voicedRuns(midi)
        for (run in runs) {
            var offset = 0.0
            for (i in run.first + 1..run.last) {
                val jump = midi[i] + offset - midi[i - 1]
                if (abs(abs(jump) - OCTAVE) < OCTAVE_TOLERANCE) offset -= OCTAVE * sign(jump)
                midi[i] += offset
            }
        }
        val context = OCTAVE_CONTEXT_MS / hopMs
        repeat(2) {
            for (run in runs) {
                val around = (maxOf(run.first - context, 0) until run.first) +
                    (run.last + 1 until minOf(run.last + 1 + context, midi.size))
                val aroundValues = around.map { midi[it] }.filterNot { it.isNaN() }
                if (aroundValues.size < context / 4) continue
                val diff = run.map { midi[it] }.median() - aroundValues.median()
                val shift = when {
                    diff > OCTAVE - OCTAVE_TOLERANCE -> -OCTAVE
                    diff < -(OCTAVE - OCTAVE_TOLERANCE) -> OCTAVE
                    else -> continue
                }
                for (i in run) midi[i] += shift
            }
        }
    }

    private fun segment(midi: DoubleArray, hopMs: Int): List<Triple<Int, Int, Int>> {
        val change = maxOf(1, MIN_CHANGE_MS / hopMs)
        val notes = mutableListOf<IntArray>()
        var current: Int? = null
        var start = 0
        var away = 0
        for (i in 0..midi.size) {
            val value = if (i < midi.size) midi[i] else Double.NaN
            val note = current
            if (value.isNaN()) {
                if (note != null) notes += intArrayOf(start, i, note)
                current = null
                away = 0
            } else if (note == null) {
                current = value.roundToInt()
                start = i
                away = 0
            } else if (abs(value - note) > HYSTERESIS) {
                away++
                if (away >= change) {
                    val cut = i - away + 1
                    notes += intArrayOf(start, cut, note)
                    current = (cut..i).map { midi[it] }.median().roundToInt()
                    start = cut
                    away = 0
                }
            } else {
                away = 0
            }
        }
        val merged = mutableListOf<IntArray>()
        for (n in notes) {
            val last = merged.lastOrNull()
            if (last != null && last[2] == n[2] && (n[0] - last[1]) * hopMs <= GAP_FILL_MS) {
                last[1] = n[1]
            } else {
                merged += n
            }
        }
        return merged
            .filter { (it[1] - it[0]) * hopMs >= MIN_NOTE_MS }
            .map { Triple(it[0], it[1], it[2]) }
    }

    private fun List<Double>.median(): Double {
        val sorted = sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[mid] else (sorted[mid - 1] + sorted[mid]) / 2
    }

    private companion object {
        const val OCTAVE = 12.0

        /** 12±2.5 반음 뛰면 옥타브 튐으로 본다. */
        const val OCTAVE_TOLERANCE = 2.5
        const val OCTAVE_CONTEXT_MS = 3000

        /** A1~D6 밖은 목소리가 아니다. */
        const val MIN_MIDI = 33.0
        const val MAX_MIDI = 86.0

        const val HYSTERESIS = 0.7
        const val MIN_CHANGE_MS = 80
        const val MIN_NOTE_MS = 120

        /** 이보다 짧은 무성 틈은 같은 음이면 잇는다. */
        const val GAP_FILL_MS = 50
    }
}
