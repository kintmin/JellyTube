package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.MelodyVariation
import com.kintmin.domain.ear_training.model.MelodyVariation.ENDING
import com.kintmin.domain.ear_training.model.MelodyVariation.INVERTED
import com.kintmin.domain.ear_training.model.MelodyVariation.MOVED
import com.kintmin.domain.ear_training.model.MelodyVariation.RHYTHM
import com.kintmin.domain.ear_training.model.MelodyVariation.SAME
import com.kintmin.domain.ear_training.model.MelodyVariation.STRETCHED
import com.kintmin.domain.ear_training.model.MelodyVariationQuestion
import com.kintmin.domain.ear_training.model.Motif
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import com.kintmin.musictheory.Scale
import kotlin.random.Random

/** 반 박을 1 로 센 음의 길이. 모두 네 박이다. */
private val RHYTHMS = listOf(
    listOf(2, 2, 2, 2),
    listOf(3, 1, 2, 2),
    listOf(1, 1, 2, 4),
    listOf(2, 1, 1, 4),
    listOf(2, 1, 1, 2, 2),
    listOf(1, 1, 2, 2, 2),
    listOf(3, 1, 1, 1, 2),
    listOf(2, 2, 1, 1, 2),
)

/** 이웃한 두 음 사이의 칸 수. 같은 음을 잇대면 한 음으로 들릴 수 있어 0 은 없다. */
private val MOVES = listOf(-2, -1, 1, 2)
private val SHIFTS = listOf(-3, -2, -1, 1, 2, 3)
private val ENDING_SHIFTS = listOf(-3, -2, 2, 3)

/** 으뜸화음의 음이 놓인 칸. 여기서 시작하고 끝나야 도를 들려주지 않아도 조가 잡힌다. */
private val TONIC_STEPS = listOf(0, 2, 4)

/** 너무 낮으면 폰 스피커에서 약하고 너무 높으면 날카롭다. */
private val MELODY_MIDI_RANGE = 55..79

private val SCALE = Scale.IONIAN.degrees.map { it.semitones }

/** 고를 수 있는 보기. */
val EarTestLevel.melodyVariations: List<MelodyVariation>
    get() = when (this) {
        EarTestLevel.BEGINNER -> listOf(SAME, MOVED, ENDING, RHYTHM)
        EarTestLevel.INTERMEDIATE -> listOf(MOVED, ENDING, RHYTHM, INVERTED, STRETCHED)
        EarTestLevel.ADVANCED -> listOf(MOVED, ENDING, RHYTHM)
    }

/** 한 문제에서 함께 바뀔 수 있는 가짓수. */
val EarTestLevel.maxVariationCount: Int get() = if (this == EarTestLevel.ADVANCED) 2 else 1

/** 정답이 될 수 있는 것들. */
internal val EarTestLevel.variationAnswers: List<Set<MelodyVariation>>
    get() {
        val singles = melodyVariations.map { setOf(it) }
        if (maxVariationCount == 1) return singles
        return singles + melodyVariations.flatMapIndexed { index, one -> melodyVariations.drop(index + 1).map { setOf(one, it) } }
    }

/** 이 문제의 멜로디를 [variations] 대로 모두 바꾼 것. */
fun MelodyVariationQuestion.motifWith(variations: Set<MelodyVariation>): Motif = variations.fold(motif) { motif, variation ->
    when (variation) {
        SAME -> motif
        MOVED -> motif.copy(steps = motif.steps.map { it + shift })
        ENDING -> motif.copy(steps = motif.steps.dropLast(1) + (motif.steps.last() + endingShift))
        RHYTHM -> motif.copy(lengths = otherLengths)
        INVERTED -> motif.copy(steps = motif.steps.map { 2 * motif.steps.first() - it })
        STRETCHED -> motif.copy(lengths = motif.lengths.map { it * 2 })
    }
}

internal fun MelodyVariationQuestion.midiOf(step: Int): Int =
    doMidi + step.floorDiv(SCALE.size) * SEMITONES_PER_OCTAVE + SCALE[step.mod(SCALE.size)]

/** 앞 문제 [previous] 와 도의 높이가 다른 다음 문제. */
fun nextMelodyVariationQuestion(
    level: EarTestLevel,
    previous: MelodyVariationQuestion?,
    random: Random = Random,
): MelodyVariationQuestion {
    // 답에 맞춰 멜로디를 고르면 첫 멜로디만 듣고 답을 짐작할 수 있다.
    val answer = level.variationAnswers.random(random)
    return generateSequence { randomQuestion(previous, answer, random) }.first { it.isClear(level) }
}

private fun randomQuestion(
    previous: MelodyVariationQuestion?,
    answer: Set<MelodyVariation>,
    random: Random,
): MelodyVariationQuestion {
    val lengths = RHYTHMS.random(random)
    val steps = (1 until lengths.size).runningFold(TONIC_STEPS.random(random)) { step, _ -> step + MOVES.random(random) }
    return MelodyVariationQuestion(
        doMidi = DO_RANGE.filter { it != previous?.doMidi }.random(random),
        motif = Motif(steps, lengths),
        shift = SHIFTS.random(random),
        endingShift = ENDING_SHIFTS.random(random),
        // 끝에서만 달라지는 리듬은 끝이 바뀐 것으로도 들린다.
        otherLengths = RHYTHMS.filter { it.size == lengths.size && it.take(2) != lengths.take(2) }.random(random),
        answer = answer,
    )
}

/** 어느 방식으로 바꿔도 답이 하나로 들리고, 듣기 편한 높이에 드는지. */
private fun MelodyVariationQuestion.isClear(level: EarTestLevel): Boolean {
    val moves = motif.steps.zipWithNext { from, to -> to - from }
    val newEnding = motif.steps.last() + endingShift
    return moves.any { it > 0 } && moves.any { it < 0 } &&
        motif.steps.last().isTonicStep && newEnding.isTonicStep &&
        newEnding != motif.steps[motif.steps.size - 2] &&
        // 옮긴 뒤 끝이 제자리로 돌아오면 끝은 그대로라고도 들린다.
        shift + endingShift != 0 &&
        level.variationAnswers.all { answer -> motifWith(answer).steps.all { midiOf(it) in MELODY_MIDI_RANGE } }
}

private val Int.isTonicStep: Boolean get() = mod(SCALE.size) in TONIC_STEPS
