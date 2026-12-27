package com.kintmin.presentation.ui.ear_training.custom_practice_run.view

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.CustomPractice
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.ear_training.model.SoundKind
import com.kintmin.domain.ear_training.rule.questions
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.QuestionProgressView
import com.kintmin.presentation.ui.ear_training.common.kindName
import com.kintmin.presentation.ui.ear_training.common.question.AskedQuestionScaffold
import com.kintmin.presentation.ui.ear_training.custom_practice_run.CustomPracticeRunIntent
import com.kintmin.presentation.ui.ear_training.custom_practice_run.CustomPracticeRunUiState
import com.kintmin.presentation.ui.ear_training.custom_practice_run.statusDescriptionOf

/** 한 문제를 듣고 답하는 화면. */
@Composable
internal fun CustomPracticeQuestionView(
    data: CustomPracticeRunUiState,
    onClickBack: () -> Unit,
    sendIntent: (CustomPracticeRunIntent) -> Unit,
) {
    AskedQuestionScaffold(
        asked = data.asked,
        title = data.practice.name,
        overline = data.practice.questions.kindName,
        statusDescriptionOf = data::statusDescriptionOf,
        onClickBack = onClickBack,
        onClickProceed = { sendIntent(CustomPracticeRunIntent.OnClickProceed) },
        onClickPart = { sendIntent(CustomPracticeRunIntent.OnClickListen(it)) },
        onAnswer = { sendIntent(CustomPracticeRunIntent.OnAnswer(it)) },
        belowTopBar = {
            QuestionProgressView(
                answeredCount = data.answers.size,
                number = if (data.asked.state.phase == Phase.GRADED) data.answers.size else data.answers.size + 1,
                count = data.practice.questionCount,
                hitCount = data.hitCount,
            )
        },
        proceedText = "결과 보기".takeIf { data.isOver },
        listensLeft = data.listensLeft,
    )
}

@Preview
@Composable
private fun CustomPracticeQuestionViewPreview() {
    JellyTubeTheme {
        CustomPracticeQuestionView(
            data = CustomPracticeRunUiState(
                practice = CustomPractice(
                    createdAtMillis = 0,
                    name = "연습 1",
                    questions = SoundKind.INTERVAL.questions,
                    listenLimit = null,
                    questionCount = 10,
                ),
                startedAtMillis = 0,
                previousGrowth = SeaCreatureGrowth(73),
            ),
            onClickBack = {},
            sendIntent = {},
        )
    }
}
