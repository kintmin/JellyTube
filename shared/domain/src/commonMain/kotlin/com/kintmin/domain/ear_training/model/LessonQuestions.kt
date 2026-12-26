package com.kintmin.domain.ear_training.model

import com.kintmin.musictheory.ChordKind

/** 과가 묻는 것. 소리는 음감 테스트의 그 난이도처럼 내고, 보기를 따로 정한 것은 답이 그 안에서만 나온다. */
sealed interface LessonQuestions {

    data class Intervals(val level: EarTestLevel, val choices: List<EarInterval>) : LessonQuestions

    data class ChordKinds(val choices: List<ChordKind>) : LessonQuestions

    data class Pitches(val test: PitchTest, val tonality: Tonality) : LessonQuestions

    data class Cadences(val level: EarTestLevel, val tonality: Tonality) : LessonQuestions

    data class BassLines(val tonality: Tonality) : LessonQuestions

    /** 앞에서 배운 [known] 에 [added] 를 더해 묻는다. 문제마다 [added] 가 하나는 든다. */
    data class Progressions(
        val tonality: Tonality,
        val known: List<ProgressionChord>,
        val added: List<ProgressionChord>,
    ) : LessonQuestions

    data class MelodyChords(val level: EarTestLevel) : LessonQuestions

    data class Meters(val level: EarTestLevel, val choices: List<Meter>) : LessonQuestions

    data class Rhythms(val test: RhythmTest, val level: EarTestLevel) : LessonQuestions

    data class MelodyVariations(val choices: List<MelodyVariation>) : LessonQuestions

    data class MelodyDictations(val level: EarTestLevel, val tonality: Tonality) : LessonQuestions
}
