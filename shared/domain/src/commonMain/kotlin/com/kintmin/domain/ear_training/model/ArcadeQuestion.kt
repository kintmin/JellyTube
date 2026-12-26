package com.kintmin.domain.ear_training.model

import com.kintmin.musictheory.ChordKind

/** 아케이드의 문제 하나. 보기는 놓인 차례로 부르고, [choiceNames] 는 기록에 그대로 저장된다. */
sealed class ArcadeQuestion(val choiceNames: List<String>, val answerIndex: Int) {

    data class ChordKinds(val question: ChordKindQuestion, val choices: List<ChordKind>) :
        ArcadeQuestion(choices.map { it.name }, choices.indexOf(question.answer))

    data class Intervals(val question: IntervalQuestion, val choices: List<EarInterval>) :
        ArcadeQuestion(choices.map { it.name }, choices.indexOf(question.answer))

    data class Cadences(val question: CadenceQuestion, val choices: List<Cadence>) :
        ArcadeQuestion(choices.map { it.name }, choices.indexOf(question.answer))

    data class MelodyVariations(val question: MelodyVariationQuestion, val choices: List<MelodyVariation>) :
        ArcadeQuestion(choices.map { it.name }, choices.indexOf(question.answer.single()))

    data class Meters(val question: MeterQuestion, val choices: List<Meter>) :
        ArcadeQuestion(choices.map { it.name }, choices.indexOf(question.answer))

    data class MelodyChords(val question: MelodyChordQuestion, val choices: List<MelodyChordAnswer>) :
        ArcadeQuestion(choices.map { it.name }, choices.indexOf(question.answer))

    /** [keys] 는 고를 수 있는 건반이다. */
    data class Pitches(val question: PitchQuestion, val keys: List<Int>) :
        ArcadeQuestion(keys.map { it.toString() }, keys.indexOf(question.answer.single()))
}
