package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.Cadence
import com.kintmin.domain.ear_training.model.CadenceQuestion
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.ProgressionChord
import com.kintmin.domain.ear_training.model.ProgressionChord.FIVE
import com.kintmin.domain.ear_training.model.ProgressionChord.FOUR
import com.kintmin.domain.ear_training.model.ProgressionChord.ONE
import com.kintmin.domain.ear_training.model.ProgressionChord.SIX
import com.kintmin.domain.ear_training.model.ProgressionChord.THREE
import com.kintmin.domain.ear_training.model.ProgressionChord.TWO
import kotlin.random.Random

/** 어떤 끝맺음이든 이어질 수 있는 앞부분. 한 끝맺음에만 어울리는 것을 넣으면 끝을 듣지 않고도 맞힌다. */
private val OPENINGS = listOf(
    listOf(ONE, FOUR, ONE),
    listOf(ONE, FIVE, ONE),
    listOf(ONE, FOUR, TWO),
    listOf(ONE, SIX, TWO),
    listOf(ONE, FIVE, SIX),
    listOf(ONE, THREE, SIX),
)

val EarTestLevel.cadences: List<Cadence>
    get() = Cadence.entries.filter { it.level <= this }

/** 앞 문제 [previous] 와 도의 높이가 다른 다음 문제. 끝맺음까지 다르게 하면 둘 중 하나를 고르는 초급은 듣지 않고도 맞힌다. */
fun nextCadenceQuestion(level: EarTestLevel, previous: CadenceQuestion?, random: Random = Random): CadenceQuestion {
    val doMidi = DO_RANGE.filter { it != previous?.doMidi }.random(random)
    val opening = OPENINGS.random(random)
    val beforeHalf = listOf(TWO, FOUR).filter { it != opening.last() }.random(random)
    // 늘 같은 자리에서 시작하면 끝맺음마다 가장 높은 음이 정해져, 화음을 듣지 않고도 맞힌다.
    val startsHigh = random.nextBoolean()
    return CadenceQuestion(
        doMidi = doMidi,
        answer = level.cadences.random(random),
        phrases = Cadence.entries.associateWith { cadence ->
            voicingsOf(doMidi, (opening + cadence.chords(beforeHalf)).map { it.tones }, startsHigh)
        },
    )
}

private fun Cadence.chords(beforeHalf: ProgressionChord): List<ProgressionChord> = when (this) {
    Cadence.AUTHENTIC -> listOf(FIVE, ONE)
    Cadence.HALF -> listOf(beforeHalf, FIVE)
    Cadence.DECEPTIVE -> listOf(FIVE, SIX)
    Cadence.PLAGAL -> listOf(FOUR, ONE)
}
