package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.ProgressionChord
import com.kintmin.domain.ear_training.model.ProgressionChord.FIVE
import com.kintmin.domain.ear_training.model.ProgressionChord.FIVE_INVERTED
import com.kintmin.domain.ear_training.model.ProgressionChord.FIVE_OF_FIVE
import com.kintmin.domain.ear_training.model.ProgressionChord.FIVE_OF_SIX
import com.kintmin.domain.ear_training.model.ProgressionChord.FIVE_SEVENTH
import com.kintmin.domain.ear_training.model.ProgressionChord.FOUR
import com.kintmin.domain.ear_training.model.ProgressionChord.MINOR_KEY_FOUR
import com.kintmin.domain.ear_training.model.ProgressionChord.MINOR_KEY_ONE
import com.kintmin.domain.ear_training.model.ProgressionChord.MINOR_KEY_ONE_INVERTED
import com.kintmin.domain.ear_training.model.ProgressionChord.MINOR_KEY_SEVEN
import com.kintmin.domain.ear_training.model.ProgressionChord.MINOR_KEY_SIX
import com.kintmin.domain.ear_training.model.ProgressionChord.MINOR_KEY_THREE
import com.kintmin.domain.ear_training.model.ProgressionChord.MINOR_KEY_TWO_SEVENTH
import com.kintmin.domain.ear_training.model.ProgressionChord.ONE
import com.kintmin.domain.ear_training.model.ProgressionChord.ONE_INVERTED
import com.kintmin.domain.ear_training.model.ProgressionChord.SIX
import com.kintmin.domain.ear_training.model.ProgressionChord.THREE
import com.kintmin.domain.ear_training.model.ProgressionChord.TWO
import com.kintmin.domain.ear_training.model.ProgressionChord.TWO_SEVENTH
import com.kintmin.domain.ear_training.model.ProgressionQuestion
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import kotlin.random.Random

const val PROGRESSION_LENGTH = 4

/** 흔히 이어지는 화음. 난이도에 없는 화음은 빼고 쓴다. */
private val Tonality.nextChords: Map<ProgressionChord, List<ProgressionChord>>
    get() = when (this) {
        Tonality.MAJOR -> mapOf(
            ONE to listOf(TWO, THREE, FOUR, FIVE, SIX, ONE_INVERTED, FIVE_INVERTED, TWO_SEVENTH, FIVE_OF_FIVE, FIVE_OF_SIX),
            TWO to listOf(FOUR, FIVE, FIVE_SEVENTH),
            THREE to listOf(FOUR, SIX),
            FOUR to listOf(ONE, TWO, FIVE, ONE_INVERTED, FIVE_SEVENTH, FIVE_OF_FIVE),
            FIVE to listOf(ONE, FOUR, SIX, ONE_INVERTED, FIVE_OF_SIX),
            SIX to listOf(TWO, FOUR, FIVE, FIVE_INVERTED, TWO_SEVENTH, FIVE_OF_FIVE),
            ONE_INVERTED to listOf(FOUR, TWO_SEVENTH),
            FIVE_INVERTED to listOf(ONE, SIX),
            TWO_SEVENTH to listOf(FIVE, FIVE_SEVENTH),
            FIVE_SEVENTH to listOf(ONE, SIX),
            FIVE_OF_FIVE to listOf(FIVE, FIVE_SEVENTH),
            FIVE_OF_SIX to listOf(FOUR, SIX),
        )

        Tonality.MINOR -> mapOf(
            MINOR_KEY_ONE to listOf(
                MINOR_KEY_THREE, MINOR_KEY_FOUR, FIVE, MINOR_KEY_SIX, MINOR_KEY_SEVEN,
                MINOR_KEY_ONE_INVERTED, FIVE_INVERTED, MINOR_KEY_TWO_SEVENTH,
            ),
            MINOR_KEY_THREE to listOf(MINOR_KEY_FOUR, MINOR_KEY_SIX, MINOR_KEY_SEVEN),
            MINOR_KEY_FOUR to listOf(MINOR_KEY_ONE, FIVE, MINOR_KEY_SEVEN, MINOR_KEY_ONE_INVERTED, FIVE_SEVENTH),
            FIVE to listOf(MINOR_KEY_ONE, MINOR_KEY_SIX, MINOR_KEY_ONE_INVERTED),
            MINOR_KEY_SIX to listOf(MINOR_KEY_THREE, MINOR_KEY_FOUR, FIVE, MINOR_KEY_SEVEN, MINOR_KEY_TWO_SEVENTH),
            MINOR_KEY_SEVEN to listOf(MINOR_KEY_ONE, MINOR_KEY_THREE, MINOR_KEY_SIX, FIVE_INVERTED),
            MINOR_KEY_ONE_INVERTED to listOf(MINOR_KEY_FOUR, MINOR_KEY_TWO_SEVENTH),
            FIVE_INVERTED to listOf(MINOR_KEY_ONE),
            MINOR_KEY_TWO_SEVENTH to listOf(FIVE, FIVE_SEVENTH),
            FIVE_SEVENTH to listOf(MINOR_KEY_ONE, MINOR_KEY_SIX),
        )
    }

private val Tonality.firstChords: List<ProgressionChord>
    get() = when (this) {
        Tonality.MAJOR -> listOf(ONE, TWO, FOUR, SIX)
        Tonality.MINOR -> listOf(MINOR_KEY_ONE, MINOR_KEY_FOUR, MINOR_KEY_SIX)
    }

/** [level] 에서 고를 수 있는 화음. 으뜸화음부터 근음이 높아지는 차례다. */
fun Tonality.progressionChords(level: EarTestLevel): List<ProgressionChord> = nextChords.keys.filter { it.level <= level }

/** [level] 에서 새로 나온 화음이 하나는 든 다음 문제. */
fun nextProgressionQuestion(
    level: EarTestLevel,
    tonality: Tonality,
    previous: ProgressionQuestion?,
    random: Random = Random,
): ProgressionQuestion {
    val (added, known) = tonality.progressionChords(level).partition { it.level == level }
    return nextProgressionQuestion(tonality, known, added, previous, random)
}

/** 앞 문제 [previous] 와 으뜸음의 높이도 진행도 다르고, [known] 과 [added] 로만 이어지며 [added] 가 하나는 든 다음 문제. */
fun nextProgressionQuestion(
    tonality: Tonality,
    known: List<ProgressionChord>,
    added: List<ProgressionChord>,
    previous: ProgressionQuestion?,
    random: Random = Random,
): ProgressionQuestion {
    val tonicMidi = DO_RANGE.filter { it != previous?.tonicMidi }.random(random)
    val answer = generateSequence { randomProgression(tonality, known + added, random) }
        .first { chords -> chords != previous?.answer && chords.any { it in added } }
    return ProgressionQuestion(tonality, tonicMidi, answer, voicingsOf(tonicMidi, answer.map { it.tones }))
}

private fun randomProgression(tonality: Tonality, chords: List<ProgressionChord>, random: Random): List<ProgressionChord> =
    generateSequence(tonality.firstChords.filter { it in chords }.random(random)) { chord ->
        tonality.nextChords.getValue(chord).filter { it in chords }.random(random)
    }.take(PROGRESSION_LENGTH).toList()

/** 7화음은 베이스가 내는 근음을 위에서 뺀다. 위는 늘 세 음이라 소리의 두께로 7화음을 알아챌 수 없다. */
internal val ProgressionChord.tones: ChordTones
    get() = ChordTones(bass = bass, upper = kind.voicing.takeLast(3).map { (root + it.semitones) % SEMITONES_PER_OCTAVE })
