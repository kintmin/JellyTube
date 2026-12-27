package com.kintmin.presentation.ui.ear_training.common.question

import com.kintmin.domain.ear_training.model.LessonQuestions
import com.kintmin.domain.ear_training.model.ProgressionChord
import com.kintmin.domain.ear_training.rule.nextBassLineQuestion
import com.kintmin.domain.ear_training.rule.nextChoiceQuestion
import com.kintmin.domain.ear_training.rule.nextMelodyDictationQuestion
import com.kintmin.domain.ear_training.rule.nextPitchQuestion
import com.kintmin.domain.ear_training.rule.nextProgressionQuestion
import com.kintmin.domain.ear_training.rule.nextRhythmQuestion
import com.kintmin.presentation.ui.ear_training.bass_line_test.BassLineTestUiState
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Sounding
import com.kintmin.presentation.ui.ear_training.melody_dictation_test.MelodyDictationTestUiState
import com.kintmin.presentation.ui.ear_training.pitch_test.PitchTestUiState
import com.kintmin.presentation.ui.ear_training.progression_test.ProgressionTestUiState
import com.kintmin.presentation.ui.ear_training.rhythm_test.RhythmTestUiState
import kotlin.random.Random

/** 지금 푸는 문제. 답하는 방식이 같은 자유 연습의 상태를 그대로 쓴다. */
sealed interface AskedQuestion {

    val state: EarTestUiState

    data class Choice(override val state: ChoiceTestUiState) : AskedQuestion

    data class Pitch(override val state: PitchTestUiState) : AskedQuestion

    data class BassLine(override val state: BassLineTestUiState) : AskedQuestion

    /** [choices] 는 과에서 배운 화음이다. */
    data class Progression(override val state: ProgressionTestUiState, val choices: List<ProgressionChord>) : AskedQuestion

    data class Rhythm(override val state: RhythmTestUiState) : AskedQuestion

    data class Dictation(override val state: MelodyDictationTestUiState) : AskedQuestion
}

/** [questions] 에서 낸 다음 문제. [previous] 를 외워 풀지 못하게 낸다. */
internal fun nextAskedQuestion(
    questions: LessonQuestions,
    previous: AskedQuestion?,
    random: Random = Random,
): AskedQuestion = when (questions) {
    is LessonQuestions.Pitches ->
        AskedQuestion.Pitch(PitchTestUiState(nextPitchQuestion(questions, (previous as? AskedQuestion.Pitch)?.state?.question, random)))

    is LessonQuestions.BassLines -> AskedQuestion.BassLine(
        BassLineTestUiState(nextBassLineQuestion(questions.tonality, (previous as? AskedQuestion.BassLine)?.state?.question, random)),
    )

    is LessonQuestions.Progressions -> AskedQuestion.Progression(
        state = ProgressionTestUiState(
            level = questions.added.maxOf { it.level },
            question = nextProgressionQuestion(
                questions.tonality,
                questions.known,
                questions.added,
                (previous as? AskedQuestion.Progression)?.state?.question,
                random,
            ),
        ),
        choices = (questions.known + questions.added).sorted(),
    )

    is LessonQuestions.Rhythms -> AskedQuestion.Rhythm(
        RhythmTestUiState(
            level = questions.level,
            question = nextRhythmQuestion(
                questions.test,
                questions.level,
                (previous as? AskedQuestion.Rhythm)?.state?.question,
                random,
            ),
        ),
    )

    is LessonQuestions.MelodyDictations -> AskedQuestion.Dictation(
        MelodyDictationTestUiState(
            level = questions.level,
            question = nextMelodyDictationQuestion(
                questions.level,
                questions.tonality,
                (previous as? AskedQuestion.Dictation)?.state?.question,
                random,
            ),
        ),
    )

    is LessonQuestions.Intervals,
    is LessonQuestions.ChordKinds,
    is LessonQuestions.Cadences,
    is LessonQuestions.ThreeChordCadences,
    is LessonQuestions.Meters,
    is LessonQuestions.MelodyVariations,
    is LessonQuestions.MelodyChords,
    -> AskedQuestion.Choice(
        ChoiceTestUiState(
            questions = questions,
            question = nextChoiceQuestion(questions, (previous as? AskedQuestion.Choice)?.state?.question, random = random),
        ),
    )
}

/** 답하는 방식과 상관없이 함께 갖는 값을 바꾼다. */
internal fun AskedQuestion.updated(phase: Phase = state.phase, sounding: Sounding? = state.sounding): AskedQuestion = when (this) {
    is AskedQuestion.Choice -> copy(state = state.copy(phase = phase, sounding = sounding))
    is AskedQuestion.Pitch -> copy(state = state.copy(phase = phase, sounding = sounding))
    is AskedQuestion.BassLine -> copy(state = state.copy(phase = phase, sounding = sounding))
    is AskedQuestion.Progression -> copy(state = state.copy(phase = phase, sounding = sounding))
    is AskedQuestion.Rhythm -> copy(state = state.copy(phase = phase, sounding = sounding))
    is AskedQuestion.Dictation -> copy(state = state.copy(phase = phase, sounding = sounding))
}
