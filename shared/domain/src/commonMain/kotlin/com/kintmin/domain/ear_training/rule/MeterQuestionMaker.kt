package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.Meter
import com.kintmin.domain.ear_training.model.MeterQuestion
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import com.kintmin.musictheory.Scale
import kotlin.math.abs
import kotlin.random.Random

private val METER_BPM_RANGE = 84..116

/** 답이 될 박자마다 고르는 마디의 수. 모두 같으면 마디가 긴 박자가 거의 언제나 더 길어, 듣지 않고 걸린 시간만으로 맞힌다. */
private val Meter.barCounts: IntRange
    get() = when (this) {
        Meter.FOUR -> 3..5
        Meter.THREE, Meter.SIX_EIGHT -> 4..6
        Meter.FIVE -> 3..4
        Meter.SEVEN -> 3..5
    }

/** 한 마디의 멜로디를 엇박으로 낼 확률. */
private val EarTestLevel.offBeatRate: Double
    get() = when (this) {
        EarTestLevel.BEGINNER -> 0.0
        EarTestLevel.INTERMEDIATE -> 0.4
        EarTestLevel.ADVANCED -> 0.7
    }

/**
 * 마디마다 하나씩 치는 화음의 근음. 으뜸음에서 센 음계의 칸 수이고, 앞에서부터 마디의 수만큼 쓴다. 이웃한 마디의 화음이
 * 달라야 마디의 시작이 들린다.
 */
private val PROGRESSIONS = listOf(
    listOf(0, 3, 0, 4, 0, 4),
    listOf(0, 5, 3, 4, 0, 3),
    listOf(0, 4, 5, 3, 4, 0),
    listOf(0, 5, 1, 4, 0, 5),
    listOf(0, 1, 4, 0, 4, 0),
)

private val TRIAD_STEPS = listOf(0, 2, 4)

/** 더 낮으면 폰 스피커가 거의 내지 못한다. */
private val BASS_RANGE = 43 until 43 + SEMITONES_PER_OCTAVE
private val CHORD_RANGE = 55 until 55 + SEMITONES_PER_OCTAVE
private val MELODY_RANGE = 67..79

/** 한 마디의 멜로디가 시작하는 자리. 3박자는 둘씩, 6/8박자는 셋씩처럼 그 박자의 묶음이 들리는 모양만 둔다. */
private val Meter.melodyShapes: List<List<Int>>
    get() = when (this) {
        Meter.FOUR -> listOf(listOf(0, 2, 4, 6), listOf(0, 4, 6), listOf(0, 2, 4), listOf(0, 2, 3, 4, 6), listOf(0, 4, 5, 6))
        Meter.THREE -> listOf(listOf(0, 2, 4), listOf(0, 4), listOf(0, 2, 3, 4), listOf(0, 2, 4, 5))
        Meter.SIX_EIGHT -> listOf(listOf(0, 3), listOf(0, 2, 3), listOf(0, 2, 3, 5), listOf(0, 1, 2, 3), listOf(0, 3, 4, 5))
        Meter.FIVE -> listOf(listOf(0, 2, 4, 6, 8), listOf(0, 4, 6), listOf(0, 2, 6, 8), listOf(0, 2, 4, 6), listOf(0, 3, 4, 6, 8))
        Meter.SEVEN -> listOf(listOf(0, 2, 4), listOf(0, 2, 4, 6), listOf(0, 1, 2, 4), listOf(0, 2, 4, 5), listOf(0, 4))
    }

/** 센박을 비우고 앞이나 뒤에서 치는 모양. 둘이나 셋으로 묶이는 자리까지 흐리면 3박자와 6/8박자의 답이 둘이 된다. */
private val Meter.offBeatShapes: List<List<Int>>
    get() = when (this) {
        Meter.FOUR -> listOf(listOf(1, 4, 6), listOf(0, 3, 6), listOf(0, 3, 4, 7), listOf(1, 3, 4, 6))
        Meter.THREE -> listOf(listOf(1, 2, 4), listOf(2, 4), listOf(1, 2, 4, 5), listOf(2, 4, 5))
        Meter.SIX_EIGHT -> listOf(listOf(1, 2, 3), listOf(2, 3, 5), listOf(1, 2, 3, 5), listOf(2, 3, 4, 5))
        Meter.FIVE -> listOf(listOf(1, 4, 6), listOf(2, 4, 6, 9), listOf(1, 2, 4, 6, 8), listOf(0, 3, 6, 9))
        Meter.SEVEN -> listOf(listOf(1, 2, 4), listOf(2, 4, 6), listOf(1, 2, 4, 5), listOf(2, 4))
    }

/** 킥과 스네어의 자리. 박자마다 하나뿐이면 박자가 아니라 그 드럼을 외운다. */
private val Meter.grooves: List<Pair<List<Int>, List<Int>>>
    get() = when (this) {
        Meter.FOUR -> listOf(listOf(0, 4) to listOf(2, 6), listOf(0, 3, 4) to listOf(2, 6), listOf(0, 5) to listOf(2, 6))
        Meter.THREE -> listOf(listOf(0) to listOf(2, 4), listOf(0) to listOf(4), listOf(0, 5) to listOf(2, 4))
        Meter.SIX_EIGHT -> listOf(listOf(0) to listOf(3), listOf(0, 5) to listOf(3), listOf(0, 2) to listOf(3))
        Meter.FIVE -> listOf(listOf(0, 6) to listOf(4, 8), listOf(0, 6) to listOf(2, 4, 8), listOf(0, 5, 6) to listOf(4, 8))
        Meter.SEVEN -> listOf(listOf(0) to listOf(2, 4), listOf(0) to listOf(4), listOf(0, 6) to listOf(2, 4))
    }

val EarTestLevel.meters: List<Meter>
    get() = when (this) {
        EarTestLevel.BEGINNER -> listOf(Meter.FOUR, Meter.THREE, Meter.SIX_EIGHT)
        EarTestLevel.INTERMEDIATE -> EarTestLevel.BEGINNER.meters + Meter.FIVE
        EarTestLevel.ADVANCED -> EarTestLevel.INTERMEDIATE.meters + Meter.SEVEN
    }

/** 앞 문제 [previous] 와 빠르기가 다른 다음 문제. 답은 [choices] 에서만 나온다. 답까지 다르게 하면 앞의 답을 지우고 고를 수 있다. */
fun nextMeterQuestion(
    level: EarTestLevel,
    previous: MeterQuestion?,
    random: Random = Random,
    choices: List<Meter> = level.meters,
): MeterQuestion {
    val tonicMidi = DO_RANGE.random(random)
    val answer = choices.random(random)
    val progression = PROGRESSIONS.random(random).take(answer.barCounts.random(random))
    return MeterQuestion(
        answer = answer,
        bpm = METER_BPM_RANGE.filter { it != previous?.bpm }.random(random),
        hasDrums = level != EarTestLevel.ADVANCED,
        phrases = choices.associateWith { barsOf(it, tonicMidi, progression, level.offBeatRate, random) },
    )
}

private fun barsOf(
    meter: Meter,
    tonicMidi: Int,
    progression: List<Int>,
    offBeatRate: Double,
    random: Random,
): List<MeterQuestion.Bar> {
    val (kicks, snares) = meter.grooves.random(random)
    var melodyStep = stepsIn(MELODY_RANGE, tonicMidi).random(random)
    return progression.mapIndexed { index, root ->
        val isLast = index == progression.lastIndex
        val shapes = if (random.nextDouble() < offBeatRate) meter.offBeatShapes else meter.melodyShapes
        val cells = if (isLast) listOf(0) else shapes.random(random)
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
    get() = if (eighthsPerCount == 1) strongCounts.map { it - 1 } else (0 until eighthsPerBar step eighthsPerCount).toList()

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
