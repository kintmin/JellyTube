package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.Meter
import com.kintmin.domain.ear_training.model.MeterQuestion
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import com.kintmin.musictheory.Scale
import kotlin.math.abs
import kotlin.random.Random

private val METER_BPM_RANGE = 84..116

/** 마디의 수가 늘 같으면 4박자가 거의 언제나 더 길어, 듣지 않고 걸린 시간만으로 맞힌다. */
private val METER_BAR_COUNT = 3..5

/**
 * 마디마다 하나씩 치는 화음의 근음. 으뜸음에서 센 음계의 칸 수이고, 앞에서부터 마디의 수만큼 쓴다. 이웃한 마디의 화음이
 * 달라야 마디의 시작이 들린다.
 */
private val PROGRESSIONS = listOf(
    listOf(0, 3, 0, 4, 0),
    listOf(0, 5, 3, 4, 0),
    listOf(0, 4, 5, 3, 4),
    listOf(0, 5, 1, 4, 0),
    listOf(0, 1, 4, 0, 4),
)

private val TRIAD_STEPS = listOf(0, 2, 4)

/** 더 낮으면 폰 스피커가 거의 내지 못한다. */
private val BASS_RANGE = 43 until 43 + SEMITONES_PER_OCTAVE
private val CHORD_RANGE = 55 until 55 + SEMITONES_PER_OCTAVE
private val MELODY_RANGE = 67..79

/** 한 마디의 멜로디가 시작하는 자리. 3박자는 둘씩, 6/8박자는 셋씩 묶여 들리는 모양만 둔다. */
private val Meter.melodyShapes: List<List<Int>>
    get() = when (this) {
        Meter.FOUR -> listOf(listOf(0, 2, 4, 6), listOf(0, 4, 6), listOf(0, 2, 4), listOf(0, 2, 3, 4, 6), listOf(0, 4, 5, 6))
        Meter.THREE -> listOf(listOf(0, 2, 4), listOf(0, 4), listOf(0, 2, 3, 4), listOf(0, 2, 4, 5))
        Meter.SIX_EIGHT -> listOf(listOf(0, 3), listOf(0, 2, 3), listOf(0, 2, 3, 5), listOf(0, 1, 2, 3), listOf(0, 3, 4, 5))
    }

/** 킥과 스네어의 자리. 박자마다 하나뿐이면 박자가 아니라 그 드럼을 외운다. */
private val Meter.grooves: List<Pair<List<Int>, List<Int>>>
    get() = when (this) {
        Meter.FOUR -> listOf(listOf(0, 4) to listOf(2, 6), listOf(0, 3, 4) to listOf(2, 6), listOf(0, 5) to listOf(2, 6))
        Meter.THREE -> listOf(listOf(0) to listOf(2, 4), listOf(0) to listOf(4), listOf(0, 5) to listOf(2, 4))
        Meter.SIX_EIGHT -> listOf(listOf(0) to listOf(3), listOf(0, 5) to listOf(3), listOf(0, 2) to listOf(3))
    }

val EarTestLevel.meters: List<Meter>
    get() = if (this == EarTestLevel.BEGINNER) listOf(Meter.FOUR, Meter.THREE) else Meter.entries

/** 앞 문제 [previous] 와 빠르기가 다른 다음 문제. 답까지 다르게 하면 둘 중 하나를 고르는 초급은 듣지 않고도 맞힌다. */
fun nextMeterQuestion(level: EarTestLevel, previous: MeterQuestion?, random: Random = Random): MeterQuestion {
    val tonicMidi = DO_RANGE.random(random)
    val progression = PROGRESSIONS.random(random).take(METER_BAR_COUNT.random(random))
    return MeterQuestion(
        answer = level.meters.random(random),
        bpm = METER_BPM_RANGE.filter { it != previous?.bpm }.random(random),
        hasDrums = level != EarTestLevel.ADVANCED,
        phrases = level.meters.associateWith { barsOf(it, tonicMidi, progression, random) },
    )
}

private fun barsOf(meter: Meter, tonicMidi: Int, progression: List<Int>, random: Random): List<MeterQuestion.Bar> {
    val (kicks, snares) = meter.grooves.random(random)
    var melodyStep = stepsIn(MELODY_RANGE, tonicMidi).random(random)
    return progression.mapIndexed { index, root ->
        val isLast = index == progression.lastIndex
        val cells = if (isLast) listOf(0) else meter.melodyShapes.random(random)
        MeterQuestion.Bar(
            bassMidi = midiOf(tonicMidi, root).into(BASS_RANGE),
            chord = TRIAD_STEPS.map { midiOf(tonicMidi, root + it).into(CHORD_RANGE) }.sorted(),
            melody = cells.associateWith { cell ->
                melodyStep = nextMelodyStep(melodyStep, root, isOnBeat = cell in meter.beatCells, tonicMidi, random)
                midiOf(tonicMidi, melodyStep)
            },
            kicks = kicks,
            snares = snares,
        )
    }
}

/** 한 마디에서 박이 시작하는 자리. */
private val Meter.beatCells: List<Int>
    get() = if (this == Meter.SIX_EIGHT) listOf(0, 3) else (0 until eighthsPerBar step eighthsPerCount).toList()

/** 박에서는 화음의 음으로, 박 사이에서는 옆 음으로 간다. */
private fun nextMelodyStep(step: Int, root: Int, isOnBeat: Boolean, tonicMidi: Int, random: Random): Int {
    val steps = stepsIn(MELODY_RANGE, tonicMidi)
    val moves = if (isOnBeat) {
        steps.filter { (it - root).mod(Scale.IONIAN.degrees.size) in TRIAD_STEPS && abs(it - step) <= 3 }
    } else {
        steps.filter { abs(it - step) == 1 }
    }
    return moves.random(random)
}

private fun stepsIn(range: IntRange, tonicMidi: Int): List<Int> = (0..2 * Scale.IONIAN.degrees.size).filter { midiOf(tonicMidi, it) in range }

private fun Int.into(range: IntRange): Int = range.first + (this - range.first).mod(SEMITONES_PER_OCTAVE)
