package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.ArcadeQuestion
import com.kintmin.domain.ear_training.model.ArcadeStage
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.LessonQuestions
import kotlin.random.Random

/** [stage] 의 다음 문제. [previous] 가 같은 게임의 문제면 그 기억으로 풀리지 않게 낸다. */
fun nextArcadeQuestion(stage: ArcadeStage, previous: ArcadeQuestion?, random: Random = Random): ArcadeQuestion =
    when (val asked = stage.questions) {
        is LessonQuestions.ChordKinds -> ArcadeQuestion.ChordKinds(
            nextChordKindQuestion(asked.choices, (previous as? ArcadeQuestion.ChordKinds)?.question, random),
            asked.choices,
        )

        is LessonQuestions.Intervals -> ArcadeQuestion.Intervals(
            nextIntervalQuestion(asked.level, (previous as? ArcadeQuestion.Intervals)?.question, random, asked.choices),
            asked.choices,
        )

        is LessonQuestions.ThreeChordCadences -> ArcadeQuestion.Cadences(
            nextThreeChordCadenceQuestion(asked.choices, (previous as? ArcadeQuestion.Cadences)?.question, random),
            asked.choices,
        )

        is LessonQuestions.MelodyVariations -> ArcadeQuestion.MelodyVariations(
            nextMelodyVariationQuestion(
                asked.choices.map { setOf(it) },
                (previous as? ArcadeQuestion.MelodyVariations)?.question,
                random,
            ),
            asked.choices,
        )

        is LessonQuestions.Meters -> ArcadeQuestion.Meters(
            nextMeterQuestion(asked.level, (previous as? ArcadeQuestion.Meters)?.question, random, asked.choices),
            asked.choices,
        )

        is LessonQuestions.MelodyChords -> ArcadeQuestion.MelodyChords(
            nextMelodyChordQuestion(asked.level, (previous as? ArcadeQuestion.MelodyChords)?.question, random),
            asked.level.melodyChordAnswers,
        )

        is LessonQuestions.Pitches -> {
            val last = (previous as? ArcadeQuestion.Pitches)?.question
            ArcadeQuestion.Pitches(
                question = if (stage.keepsTonic && last != null) {
                    nextPitchQuestionInKeyOf(last, random)
                } else {
                    nextPitchQuestion(asked.test, asked.tonality, last, random)
                },
                keys = asked.test.keysIn(asked.tonality).sorted(),
            )
        }

        is LessonQuestions.Cadences,
        is LessonQuestions.BassLines,
        is LessonQuestions.Progressions,
        is LessonQuestions.Rhythms,
        is LessonQuestions.MelodyDictations,
        -> error("아케이드에서 묻지 않는 것이다: $asked")
    }
