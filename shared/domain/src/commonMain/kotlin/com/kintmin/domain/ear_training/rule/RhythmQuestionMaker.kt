package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.RhythmFeature
import com.kintmin.domain.ear_training.model.RhythmHit
import com.kintmin.domain.ear_training.model.RhythmLine
import com.kintmin.domain.ear_training.model.RhythmQuestion
import com.kintmin.domain.ear_training.model.RhythmQuestion.Companion.BEATS
import com.kintmin.domain.ear_training.model.RhythmTest
import kotlin.math.abs
import kotlin.random.Random

private const val EIGHTHS = 2
private const val SIXTEENTHS = 4
private const val EIGHTH_CELLS = BEATS * EIGHTHS

private val BEGINNER_HIT_COUNT = 3..5
private val INTERMEDIATE_HIT_COUNT = 5..9
private val KICK_COUNT = 2..4

/** 한 박을 넷으로 나눴을 때 소리가 나는 칸. 곡에서 흔한 모양만 둔다. */
private val BEAT_SHAPES = listOf(
    emptyList(),
    listOf(0),
    listOf(2),
    listOf(0, 2),
    listOf(0, 3),
    listOf(0, 1),
    listOf(0, 2, 3),
    listOf(0, 1, 2),
    listOf(0, 1, 2, 3),
    listOf(1, 3),
    listOf(3),
)

/** 8분음표 칸으로 센 둘째 박과 넷째 박. */
private val BACKBEAT = listOf(2, 6)

/** 8분음표 칸으로 센 스네어의 자리. 둘째 박과 넷째 박을 치는 것과 거기서 조금 벗어난 것이다. */
private val SNARE_CELLS = listOf(
    BACKBEAT,
    listOf(2, 6, 7),
    listOf(2, 5, 6),
    listOf(2, 5),
    listOf(3, 6),
    listOf(4),
)

/** 이웃한 두 음 사이의 음계 칸 수. */
private val STEPWISE_MOVES = listOf(-1, 1)
private val LEAPING_MOVES = (-5..5).toList()

/** 완전 4도. 이만큼은 뛰어야 옆 음으로 움직이는 멜로디와 갈린다. */
private const val LEAP_SEMITONES = 5

/** 너무 낮으면 폰 스피커에서 약하고 너무 높으면 날카롭다. */
private val RHYTHM_MELODY_MIDI_RANGE = 57..76

/** 앞 문제 [previous] 와 리듬이 다른 다음 문제. */
fun nextRhythmQuestion(test: RhythmTest, level: EarTestLevel, previous: RhythmQuestion?, random: Random = Random): RhythmQuestion =
    generateSequence {
        when (test) {
            RhythmTest.DRUMS -> drumQuestion(level, random)
            RhythmTest.MELODY -> melodyQuestion(level, random)
        }
    }.first { it.answer != previous?.answer }

private fun drumQuestion(level: EarTestLevel, random: Random): RhythmQuestion = when (level) {
    EarTestLevel.BEGINNER -> snareQuestion(EIGHTHS, eighthCells(BEGINNER_HIT_COUNT, random))
    EarTestLevel.INTERMEDIATE -> snareQuestion(SIXTEENTHS, intermediateCells(random))
    EarTestLevel.ADVANCED -> grooveQuestion(random)
}

private fun melodyQuestion(level: EarTestLevel, random: Random): RhythmQuestion {
    val isBeginner = level == EarTestLevel.BEGINNER
    val cells = (if (isBeginner) eighthCells(BEGINNER_HIT_COUNT, random) else intermediateCells(random)).sorted()
    return RhythmQuestion(
        test = RhythmTest.MELODY,
        lines = listOf(RhythmLine.MELODY),
        cellsPerBeat = if (isBeginner) EIGHTHS else SIXTEENTHS,
        answer = cells.map { RhythmHit(RhythmLine.MELODY, it) }.toSet(),
        melody = cells.zip(melodyMidis(cells.size, isLeaping = level == EarTestLevel.ADVANCED, random)).toMap(),
    )
}

private fun melodyMidis(size: Int, isLeaping: Boolean, random: Random): List<Int> {
    val moves = if (isLeaping) LEAPING_MOVES else STEPWISE_MOVES
    return generateSequence {
        val doMidi = DO_RANGE.random(random)
        val steps = (1 until size).runningFold(TONIC_STEPS.random(random)) { step, _ -> step + moves.random(random) }
        steps.map { majorMidiOf(doMidi, it) }
    }.first { midis ->
        midis.all { it in RHYTHM_MELODY_MIDI_RANGE } &&
            (!isLeaping || midis.zipWithNext().any { (from, to) -> abs(to - from) >= LEAP_SEMITONES })
    }
}

/** 킥은 폰 스피커에서 약해, 한 가지 소리로 물을 때는 스네어로 묻는다. */
private fun snareQuestion(cellsPerBeat: Int, cells: Collection<Int>) = RhythmQuestion(
    test = RhythmTest.DRUMS,
    lines = listOf(RhythmLine.SNARE),
    cellsPerBeat = cellsPerBeat,
    answer = cells.map { RhythmHit(RhythmLine.SNARE, it) }.toSet(),
)

/** 8분음표로 나눈 한 마디에서 고른 칸. 박에 맞는 소리와 박 사이의 소리가 다 있어야 둘을 가려 듣는다. */
internal fun eighthCells(count: IntRange, random: Random): List<Int> = generateSequence {
    (0 until EIGHTH_CELLS).shuffled(random).take(count.random(random))
}.first { cells -> cells.any { it % EIGHTHS == 0 } && cells.any { it % EIGHTHS != 0 } }

private fun intermediateCells(random: Random): List<Int> = generateSequence {
    (0 until BEATS).flatMap { beat -> BEAT_SHAPES.random(random).map { beat * SIXTEENTHS + it } }
}.first { cells -> cells.size in INTERMEDIATE_HIT_COUNT && cells.any { it % 2 != 0 } && cells.syncopatedBeats.isNotEmpty() }

/** 16분음표 칸으로 센 리듬에서, 비어 있는데 바로 앞의 반 박 안에서 소리가 난 박. */
private val List<Int>.syncopatedBeats: List<Int>
    get() = (1 until BEATS).filter { beat ->
        val beatCell = beat * SIXTEENTHS
        beatCell !in this && any { it in beatCell - SIXTEENTHS / 2 until beatCell }
    }

/** 채점한 뒤에 알려 줄 이 리듬의 특징. */
val RhythmQuestion.feature: RhythmFeature
    get() {
        if (RhythmLine.KICK in lines) return grooveFeatureOf(answer.filter { it.line == RhythmLine.SNARE }.map { it.cell })
        val cells = answer.map { it.cell }
        if (cellsPerBeat == EIGHTHS) return RhythmFeature.Offbeat((0 until BEATS).filter { it * EIGHTHS + 1 in cells })
        val fullBeats = (0 until BEATS).filter { beat -> cells.count { it / SIXTEENTHS == beat } == SIXTEENTHS }
        return if (fullBeats.isNotEmpty()) RhythmFeature.Sixteenths(fullBeats) else RhythmFeature.Syncopation(cells.syncopatedBeats)
    }

private fun grooveFeatureOf(snares: List<Int>): RhythmFeature = when {
    snares.containsAll(BACKBEAT) -> if (snares.size == BACKBEAT.size) RhythmFeature.Backbeat else RhythmFeature.BackbeatWithExtra
    snares.none { it in BACKBEAT } -> RhythmFeature.HalfTime
    else -> RhythmFeature.ShiftedBackbeat
}

private fun grooveQuestion(random: Random): RhythmQuestion {
    val snares = SNARE_CELLS.random(random)
    // 첫 박의 킥이 마디의 시작을 알린다.
    val kicks = listOf(0) + (1 until EIGHTH_CELLS).filter { it !in snares }.shuffled(random).take(KICK_COUNT.random(random) - 1)
    return RhythmQuestion(
        test = RhythmTest.DRUMS,
        lines = listOf(RhythmLine.SNARE, RhythmLine.KICK),
        cellsPerBeat = EIGHTHS,
        answer = (snares.map { RhythmHit(RhythmLine.SNARE, it) } + kicks.map { RhythmHit(RhythmLine.KICK, it) }).toSet(),
    )
}
