package com.kintmin.presentation.ui.ear_training.common.question

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.ChoiceQuestion
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarTestStep
import com.kintmin.domain.ear_training.rule.motifWith
import com.kintmin.presentation.ui.ear_training.common.AnswerSlotsView
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.nameOf
import com.kintmin.presentation.ui.ear_training.common.textIn
import com.kintmin.presentation.ui.ear_training.melody_variation_test.MotifComparisonView

/** 고른 차례나 달라진 멜로디처럼, 답을 고르는 자리만으로 보이지 않는 것. */
@Composable
internal fun AnswerSummaryView(asked: AskedQuestion, onAnswer: (AnswerIntent) -> Unit) {
    if (asked.state.phase == Phase.READY) return
    val soundingSlot = (asked.state.sounding?.step as? EarTestStep.Chord)?.order
    when (asked) {
        is AskedQuestion.BassLine -> AnswerSlotsView(
            slots = asked.state.slots,
            noun = "음",
            nameOf = asked.state.question.tonality::nameOf,
            onClickSlot = { onAnswer(AnswerIntent.OnClickSlot(it)) },
            soundingSlot = soundingSlot,
        )

        is AskedQuestion.Progression -> AnswerSlotsView(
            slots = asked.state.slots,
            noun = "화음",
            nameOf = { it.textIn(asked.state.question.tonality).name },
            spokenNameOf = { it.textIn(asked.state.question.tonality).spoken },
            onClickSlot = { onAnswer(AnswerIntent.OnClickSlot(it)) },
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

@Preview
@Composable
private fun AnswerSummaryViewPreview() {
    JellyTubeTheme {
        AnswerSummaryView(
            asked = nextAskedQuestion(EarLesson.PROGRESSION_PRIMARY.questions, previous = null).updated(phase = Phase.ANSWERING),
            onAnswer = {},
        )
    }
}
