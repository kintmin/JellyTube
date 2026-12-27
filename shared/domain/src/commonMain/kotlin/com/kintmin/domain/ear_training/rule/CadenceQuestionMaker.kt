package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.Cadence
import com.kintmin.domain.ear_training.model.CadencePhrase
import com.kintmin.domain.ear_training.model.CadenceQuestion
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.ProgressionChord
import com.kintmin.domain.ear_training.model.ProgressionChord.FIVE
import com.kintmin.domain.ear_training.model.ProgressionChord.FOUR
import com.kintmin.domain.ear_training.model.ProgressionChord.MINOR_KEY_FOUR
import com.kintmin.domain.ear_training.model.ProgressionChord.MINOR_KEY_ONE
import com.kintmin.domain.ear_training.model.ProgressionChord.MINOR_KEY_SEVEN
import com.kintmin.domain.ear_training.model.ProgressionChord.MINOR_KEY_SIX
import com.kintmin.domain.ear_training.model.ProgressionChord.MINOR_KEY_THREE
import com.kintmin.domain.ear_training.model.ProgressionChord.ONE
import com.kintmin.domain.ear_training.model.ProgressionChord.SIX
import com.kintmin.domain.ear_training.model.ProgressionChord.THREE
import com.kintmin.domain.ear_training.model.ProgressionChord.TWO
import com.kintmin.domain.ear_training.model.Tonality
import kotlin.random.Random

/** 으뜸음에서 5도 위의 음. 으뜸화음과 딸림화음에 함께 든다. */
private const val FIFTH = 7

/** 어떤 끝맺음이든 이어질 수 있는 앞부분. 한 끝맺음에만 어울리는 것을 넣으면 끝을 듣지 않고도 맞힌다. */
private val Tonality.openings: List<List<ProgressionChord>>
    get() = when (this) {
        Tonality.MAJOR -> listOf(
            listOf(ONE, FOUR, ONE),
            listOf(ONE, FIVE, ONE),
            listOf(ONE, FOUR, TWO),
            listOf(ONE, SIX, TWO),
            listOf(ONE, FIVE, SIX),
            listOf(ONE, THREE, SIX),
        )

        Tonality.MINOR -> listOf(
            listOf(MINOR_KEY_ONE, MINOR_KEY_FOUR, MINOR_KEY_ONE),
            listOf(MINOR_KEY_ONE, FIVE, MINOR_KEY_ONE),
            listOf(MINOR_KEY_ONE, MINOR_KEY_SEVEN, MINOR_KEY_ONE),
            listOf(MINOR_KEY_ONE, FIVE, MINOR_KEY_SIX),
            listOf(MINOR_KEY_ONE, MINOR_KEY_SEVEN, MINOR_KEY_SIX),
            listOf(MINOR_KEY_ONE, MINOR_KEY_THREE, MINOR_KEY_SIX),
        )
    }

/** 반마침에서 딸림화음 앞에 오는 화음. */
private val Tonality.chordsBeforeHalf: List<ProgressionChord>
    get() = when (this) {
        Tonality.MAJOR -> listOf(TWO, FOUR)
        Tonality.MINOR -> listOf(MINOR_KEY_FOUR, MINOR_KEY_SIX)
    }

val EarTestLevel.cadences: List<Cadence>
    get() = Cadence.entries.filter { it.level <= this }

/**
 * 앞 문제 [previous] 와 으뜸음의 높이가 다른 다음 문제. 답은 [choices] 에서만 나온다. 끝맺음까지 다르게 하면 둘 중 하나를 고를 때
 * 듣지 않고도 맞힌다.
 */
fun nextCadenceQuestion(
    level: EarTestLevel,
    tonality: Tonality,
    previous: CadenceQuestion?,
    random: Random = Random,
    choices: List<Cadence> = level.cadences,
): CadenceQuestion {
    val tonicMidi = DO_RANGE.filter { it != previous?.tonicMidi }.random(random)
    val opening = tonality.openings.random(random)
    val beforeHalf = tonality.chordsBeforeHalf.filter { it != opening.last() }.random(random)
    val startsHigh = random.nextBoolean()
    // 가장 높은 끝음이 한 끝맺음에서만 나오면 그 음만 외워 맞힌다. 반마침과 거짓마침은 끝음이 하나로 정해져 있어, 그 하나와만 견줄
    // 때는 으뜸음으로 돌아오는 끝도 같은 음으로 끝낸다.
    val third = tonality.scale.degrees[2].semitones
    val tonicTop = when {
        Cadence.DECEPTIVE !in choices && Cadence.HALF in choices -> FIFTH
        Cadence.HALF !in choices && Cadence.DECEPTIVE in choices -> third
        else -> listOf(third, FIFTH).random(random)
    }
    return CadenceQuestion(
        tonality = tonality,
        tonicMidi = tonicMidi,
        answer = choices.random(random),
        phrases = Cadence.entries.associateWith { cadence ->
            val chords = opening + cadence.chords(tonality, beforeHalf)
            val lastTop = when (cadence) {
                Cadence.AUTHENTIC, Cadence.PLAGAL -> tonicTop
                Cadence.HALF -> FIFTH
                Cadence.DECEPTIVE -> third
            }
            CadencePhrase(chords, voicingsOf(tonicMidi, chords.map { it.tones }, startsHigh, lastTop))
        },
    )
}

/**
 * 장조의 으뜸화음에서 시작하는 세 화음의 끝맺음. 앞 문제 [previous] 와 으뜸음의 높이가 다르다. 가장 높은 끝음은 [choices] 의
 * 끝맺음마다 같아, 그 음만 듣고 고를 수 없다. 그래서 끝 화음에 함께 든 음이 없는 반마침과 거짓마침은 같이 넘길 수 없다.
 */
fun nextThreeChordCadenceQuestion(
    choices: List<Cadence>,
    previous: CadenceQuestion?,
    random: Random = Random,
): CadenceQuestion {
    val tonicMidi = DO_RANGE.filter { it != previous?.tonicMidi }.random(random)
    val startsHigh = random.nextBoolean()
    val third = Tonality.MAJOR.scale.degrees[2].semitones
    val lastTop = when {
        Cadence.HALF in choices -> FIFTH
        Cadence.DECEPTIVE in choices -> third
        else -> listOf(third, FIFTH).random(random)
    }
    return CadenceQuestion(
        tonality = Tonality.MAJOR,
        tonicMidi = tonicMidi,
        answer = choices.random(random),
        phrases = choices.associateWith { cadence ->
            val chords = cadence.threeChords
            CadencePhrase(chords, voicingsOf(tonicMidi, chords.map { it.tones }, startsHigh, lastTop))
        },
    )
}

/** 장조의 으뜸화음에서 시작해 이 끝맺음으로 끝나는 세 화음. */
val Cadence.threeChords: List<ProgressionChord> get() = listOf(ONE) + chords(Tonality.MAJOR, beforeHalf = FOUR)

private fun Cadence.chords(tonality: Tonality, beforeHalf: ProgressionChord): List<ProgressionChord> {
    val isMinor = tonality == Tonality.MINOR
    val tonic = if (isMinor) MINOR_KEY_ONE else ONE
    return when (this) {
        Cadence.AUTHENTIC -> listOf(FIVE, tonic)
        Cadence.HALF -> listOf(beforeHalf, FIVE)
        Cadence.DECEPTIVE -> listOf(FIVE, if (isMinor) MINOR_KEY_SIX else SIX)
        Cadence.PLAGAL -> listOf(if (isMinor) MINOR_KEY_FOUR else FOUR, tonic)
    }
}
