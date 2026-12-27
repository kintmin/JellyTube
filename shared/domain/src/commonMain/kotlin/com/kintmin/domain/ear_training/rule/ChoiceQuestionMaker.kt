package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.ChoiceQuestion
import com.kintmin.domain.ear_training.model.LessonQuestions
import kotlin.random.Random

/**
 * [asked] 의 다음 문제. [previous] 가 같은 것을 묻는 문제면 그 기억으로 풀리지 않게 낸다. [keepsTonic] 이면 음을 묻는 문제의
 * 으뜸음을 [previous] 에서 이어 쓴다.
 */
fun nextChoiceQuestion(
    asked: LessonQuestions,
    previous: ChoiceQuestion?,
    keepsTonic: Boolean = false,
    random: Random = Random,
): ChoiceQuestion =
    when (asked) {
        is LessonQuestions.ChordKinds -> ChoiceQuestion.ChordKinds(
            nextChordKindQuestion(asked.choices, (previous as? ChoiceQuestion.ChordKinds)?.question, random),
            asked.choices,
        )

        is LessonQuestions.Intervals -> ChoiceQuestion.Intervals(
            nextIntervalQuestion(asked.level, (previous as? ChoiceQuestion.Intervals)?.question, random, asked.choices),
            asked.choices,
        )

        is LessonQuestions.Cadences -> ChoiceQuestion.Cadences(
            nextCadenceQuestion(
                asked.level,
                asked.tonality,
                (previous as? ChoiceQuestion.Cadences)?.question,
                random,
                asked.choices,
            ),
            asked.choices,
        )

        is LessonQuestions.ThreeChordCadences -> ChoiceQuestion.Cadences(
            nextThreeChordCadenceQuestion(asked.choices, (previous as? ChoiceQuestion.Cadences)?.question, random),
            asked.choices,
        )

        is LessonQuestions.MelodyVariations -> ChoiceQuestion.MelodyVariations(
            nextMelodyVariationQuestion(
                asked.choices.map { setOf(it) },
                (previous as? ChoiceQuestion.MelodyVariations)?.question,
                random,
            ),
            asked.choices,
        )

        is LessonQuestions.Meters -> ChoiceQuestion.Meters(
            nextMeterQuestion(asked.level, (previous as? ChoiceQuestion.Meters)?.question, random, asked.choices),
            asked.choices,
        )

        is LessonQuestions.MelodyChords -> ChoiceQuestion.MelodyChords(
            nextMelodyChordQuestion(asked.level, (previous as? ChoiceQuestion.MelodyChords)?.question, random),
            asked.level.melodyChordAnswers,
        )

        is LessonQuestions.Pitches -> {
            val last = (previous as? ChoiceQuestion.Pitches)?.question
            ChoiceQuestion.Pitches(
                question = if (keepsTonic && last != null) {
                    nextPitchQuestionInKeyOf(last, random)
                } else {
                    nextPitchQuestion(asked, last, random)
                },
                keys = asked.test.keysIn(asked.tonality).sorted(),
            )
        }

        is LessonQuestions.BassLines,
        is LessonQuestions.Progressions,
        is LessonQuestions.Rhythms,
        is LessonQuestions.MelodyDictations,
        -> error("보기 하나를 고르는 문제가 아니다: $asked")
    }
