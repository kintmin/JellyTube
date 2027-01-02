package com.kintmin.presentation.ui.ear_training.choice_exam_run.view

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.ui.ear_training.choice_exam_run.ChoiceExamRunIntent
import com.kintmin.presentation.ui.ear_training.choice_exam_run.ChoiceExamRunUiState
import com.kintmin.presentation.ui.ear_training.choice_exam_run.choiceExamNameOf
import com.kintmin.presentation.ui.ear_training.choice_exam_run.examQuestionsOf
import com.kintmin.presentation.ui.ear_training.choice_exam_run.proceedText
import com.kintmin.presentation.ui.ear_training.choice_exam_run.statusDescription
import com.kintmin.presentation.ui.ear_training.choice_exam_run.statusTitle
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.QuestionProgressView
import com.kintmin.presentation.ui.ear_training.common.kindName
import com.kintmin.presentation.ui.ear_training.common.question.AskedQuestionScaffold

/** 한 문제를 듣고 답하는 화면. 다시 듣는 버튼이 없고, 맞고 틀린 것을 알리지 않는다. */
@Composable
internal fun ChoiceExamQuestionView(
    data: ChoiceExamRunUiState,
    onClickBack: () -> Unit,
    sendIntent: (ChoiceExamRunIntent) -> Unit,
) {
    AskedQuestionScaffold(
        asked = data.current.asked,
        title = choiceExamNameOf(data.stage),
        overline = data.current.lesson.questions.kindName,
        statusDescriptionOf = { data.statusDescription },
        onClickBack = onClickBack,
        onClickProceed = { sendIntent(ChoiceExamRunIntent.OnClickProceed) },
        onClickPart = {},
        onAnswer = { sendIntent(ChoiceExamRunIntent.OnAnswer(it)) },
        belowTopBar = {
            QuestionProgressView(
                answeredCount = data.answeredCount,
                number = data.answeredCount + 1,
                count = data.questions.size,
                hitCount = null,
            )
        },
        statusTitle = data.statusTitle,
        proceedText = data.proceedText.takeIf { data.current.asked.state.phase != Phase.READY },
        parts = emptyList(),
    )
}

@Preview
@Composable
private fun ChoiceExamQuestionViewPreview() {
    JellyTubeTheme {
        ChoiceExamQuestionView(
            data = ChoiceExamRunUiState(stage = 2, questions = examQuestionsOf(stage = 2, seed = 1), startedAtMillis = 0),
            onClickBack = {},
            sendIntent = {},
        )
    }
}
