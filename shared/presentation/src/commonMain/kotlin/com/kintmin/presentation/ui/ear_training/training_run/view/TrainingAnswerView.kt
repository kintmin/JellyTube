package com.kintmin.presentation.ui.ear_training.training_run.view

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.ChoiceQuestion
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarTestStep
import com.kintmin.domain.ear_training.rule.motifWith
import com.kintmin.presentation.ui.ear_training.common.AnswerChoicesView
import com.kintmin.presentation.ui.ear_training.common.AnswerSlotsView
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Sounding
import com.kintmin.presentation.ui.ear_training.common.PianoAnswerView
import com.kintmin.presentation.ui.ear_training.common.nameOf
import com.kintmin.presentation.ui.ear_training.common.textIn
import com.kintmin.presentation.ui.ear_training.melody_dictation_test.view.MelodyGridView
import com.kintmin.presentation.ui.ear_training.melody_variation_test.MotifComparisonView
import com.kintmin.presentation.ui.ear_training.progression_test.CHORD_MIN_WIDTH
import com.kintmin.presentation.ui.ear_training.rhythm_test.RhythmGridView
import com.kintmin.presentation.ui.ear_training.training.choiceTexts
import com.kintmin.presentation.ui.ear_training.training_run.AskedQuestion
import com.kintmin.presentation.ui.ear_training.training_run.TrainingRunIntent
import com.kintmin.presentation.ui.ear_training.training_run.TrainingRunIntent.OnAnswer
import com.kintmin.presentation.ui.ear_training.training_run.nextAskedQuestion
import com.kintmin.presentation.ui.ear_training.training_run.updated

/** 답을 고르는 보기, 건반이나 칸. */
@Composable
internal fun TrainingAnswerView(asked: AskedQuestion, onAnswer: (OnAnswer) -> Unit, modifier: Modifier = Modifier) {
    val isEnabled = asked.state.phase != Phase.READY
    when (asked) {
        is AskedQuestion.Choice -> {
            val texts = asked.state.questions.choiceTexts
            AnswerChoicesView(
                modifier = modifier,
                choices = texts.indices.toList(),
                textOf = texts::get,
                minChoiceWidth = asked.state.question.choiceMinWidth,
                enabled = isEnabled,
                markOf = asked.state::markOf,
                soundingChoice = asked.state.soundingChoice,
                marksSoundInline = true,
                onClickChoice = { onAnswer(TrainingRunIntent.OnClickChoice(it)) },
            )
        }

        is AskedQuestion.Pitch -> {
            val tonality = asked.state.question.tonality
            PianoAnswerView(
                modifier = modifier,
                keyStateOf = asked.state::keyStateOf,
                enabled = isEnabled,
                onClickKey = { onAnswer(TrainingRunIntent.OnClickKey(it)) },
                tonality = tonality,
                soundingKey = asked.state.sounding.keyIn(tonality.tonicKey),
            )
        }

        is AskedQuestion.BassLine -> {
            val tonality = asked.state.question.tonality
            PianoAnswerView(
                modifier = modifier,
                keyStateOf = asked.state::keyStateOf,
                enabled = isEnabled,
                onClickKey = { onAnswer(TrainingRunIntent.OnClickKey(it)) },
                tonality = tonality,
                soundingKey = asked.state.sounding.keyIn(tonality.tonicKey),
            )
        }

        is AskedQuestion.Progression -> AnswerChoicesView(
            modifier = modifier,
            choices = asked.choices,
            textOf = { it.textIn(asked.state.question.tonality) },
            minChoiceWidth = CHORD_MIN_WIDTH,
            // 뒤에 놓인 것이 이 과에서 새로 배우는 화음이라, 줄이 넘쳐 잘리면 안 된다.
            fillsLastRow = false,
            enabled = isEnabled,
            onClickChoice = { onAnswer(TrainingRunIntent.OnClickChord(it)) },
        )

        is AskedQuestion.Rhythm -> RhythmGridView(
            modifier = modifier,
            question = asked.state.question,
            isReady = !isEnabled,
            isEditable = asked.state.phase == Phase.ANSWERING,
            markOf = asked.state::markOf,
            soundingCells = asked.state.soundingCells,
            onClickCell = { onAnswer(TrainingRunIntent.OnClickCell(it)) },
        )

        is AskedQuestion.Dictation ->
            MelodyGridView(modifier = modifier, data = asked.state, sendIntent = { onAnswer(TrainingRunIntent.OnEditMelody(it)) })
    }
}

/** 고른 차례나 달라진 멜로디처럼, 답을 고르는 자리만으로 보이지 않는 것. */
@Composable
internal fun TrainingAnswerSummaryView(asked: AskedQuestion, onAnswer: (OnAnswer) -> Unit) {
    if (asked.state.phase == Phase.READY) return
    val soundingSlot = (asked.state.sounding?.step as? EarTestStep.Chord)?.order
    when (asked) {
        is AskedQuestion.BassLine -> AnswerSlotsView(
            slots = asked.state.slots,
            noun = "음",
            nameOf = asked.state.question.tonality::nameOf,
            onClickSlot = { onAnswer(TrainingRunIntent.OnClickSlot(it)) },
            soundingSlot = soundingSlot,
        )

        is AskedQuestion.Progression -> AnswerSlotsView(
            slots = asked.state.slots,
            noun = "화음",
            nameOf = { it.textIn(asked.state.question.tonality).name },
            spokenNameOf = { it.textIn(asked.state.question.tonality).spoken },
            onClickSlot = { onAnswer(TrainingRunIntent.OnClickSlot(it)) },
            soundingSlot = soundingSlot,
        )

        is AskedQuestion.Choice -> {
            val variations = asked.state.question as? ChoiceQuestion.MelodyVariations
            // 채점하기 전에 보이면 듣지 않고도 맞힌다.
            if (variations != null && asked.state.phase == Phase.GRADED) {
                val shown = variations.choices[asked.state.soundingChoice ?: variations.answerIndex]
                MotifComparisonView(original = variations.question.motif, compared = variations.question.motifWith(setOf(shown)))
            }
        }

        is AskedQuestion.Pitch, is AskedQuestion.Rhythm, is AskedQuestion.Dictation -> Unit
    }
}

private fun Sounding?.keyIn(tonicKey: Int): Int? = when (val step = this?.step) {
    EarTestStep.Tonic -> tonicKey
    is EarTestStep.Key -> step.key
    else -> null
}

/** 더 좁으면 보기의 글이 세 줄이 된다. */
private val ChoiceQuestion.choiceMinWidth: Dp
    get() = when (this) {
        is ChoiceQuestion.Intervals, is ChoiceQuestion.Meters -> 88.dp
        is ChoiceQuestion.MelodyVariations -> 100.dp
        is ChoiceQuestion.ChordKinds,
        is ChoiceQuestion.Cadences,
        is ChoiceQuestion.MelodyChords,
        is ChoiceQuestion.Pitches,
        -> 132.dp
    }

@Preview
@Composable
private fun TrainingAnswerViewPreview() {
    JellyTubeTheme {
        TrainingAnswerView(
            asked = nextAskedQuestion(EarLesson.INTERVAL_SIXTH.questions, previous = null).updated(phase = Phase.ANSWERING),
            onAnswer = {},
        )
    }
}

@Preview
@Composable
private fun TrainingAnswerSummaryViewPreview() {
    JellyTubeTheme {
        TrainingAnswerSummaryView(
            asked = nextAskedQuestion(EarLesson.PROGRESSION_PRIMARY.questions, previous = null).updated(phase = Phase.ANSWERING),
            onAnswer = {},
        )
    }
}
