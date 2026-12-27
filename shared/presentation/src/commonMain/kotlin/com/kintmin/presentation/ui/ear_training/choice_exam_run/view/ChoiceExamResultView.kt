package com.kintmin.presentation.ui.ear_training.choice_exam_run.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.presentation.ui.ear_training.choice_exam_run.ChoiceExamRunIntent
import com.kintmin.presentation.ui.ear_training.choice_exam_run.ChoiceExamRunUiState
import com.kintmin.presentation.ui.ear_training.choice_exam_run.answeredWith
import com.kintmin.presentation.ui.ear_training.choice_exam_run.examQuestionsOf
import com.kintmin.presentation.ui.ear_training.choice_exam_run.resultText
import com.kintmin.presentation.ui.ear_training.common.EarResultScaffold
import com.kintmin.presentation.ui.ear_training.common.GrownLengthView
import com.kintmin.presentation.ui.ear_training.common.NewBadgesView
import com.kintmin.presentation.ui.ear_training.common.ResultActionBar
import com.kintmin.presentation.ui.ear_training.common.question.answerNames
import com.kintmin.presentation.ui.ear_training.practice_room.choiceExamNameOf

/** 채점한 결과. 점수와 종류마다 맞힌 수, 자란 길이를 보여 주고, 틀린 문제를 다시 들려준다. */
@Composable
internal fun ChoiceExamResultView(
    data: ChoiceExamRunUiState,
    onClickLeave: () -> Unit,
    sendIntent: (ChoiceExamRunIntent) -> Unit,
) {
    EarResultScaffold(
        growth = data.growth,
        bottomBar = {
            ResultActionBar(
                secondaryText = "한 번 더",
                onClickSecondary = { sendIntent(ChoiceExamRunIntent.OnClickRestart) },
                primaryText = "마치기",
                onClickPrimary = onClickLeave,
            )
        },
        content = { modifier ->
            Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(24.dp)) {
                ScoreView(modifier = Modifier.padding(horizontal = screenHorizontalMargin), data = data)
                MissedQuestionsView(
                    questions = data.questions,
                    replayed = data.replayed,
                    onClickQuestion = { sendIntent(ChoiceExamRunIntent.OnClickReplay(it)) },
                )
            }
        },
    )
}

@Composable
private fun ScoreView(data: ChoiceExamRunUiState, modifier: Modifier = Modifier) {
    val previous = data.previousGrowth
    val growth = data.growth
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(24.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                modifier = Modifier.semantics { heading() },
                text = "${choiceExamNameOf(data.stage)} ${data.score}점",
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(text = data.resultText, style = MaterialTheme.typography.bodyLarge, color = JellyTubeTheme.colors.contentSubtle)
        }
        ExamKindScoresView(questions = data.questions)
        if (previous != null && growth != null && growth != previous) GrownLengthView(previous = previous, growth = growth)
        if (data.newBadges.isNotEmpty()) NewBadgesView(badges = data.newBadges)
    }
}

private val previewData = examQuestionsOf(stage = 1, seed = 1).let { questions ->
    ChoiceExamRunUiState(
        stage = 1,
        questions = questions.mapIndexed { index, question ->
            question.answeredWith(question.asked.answerNames.run { if (index % 7 == 0) 0 else choices.indexOf(answer) })
        },
        startedAtMillis = 0,
        answeredCount = questions.size,
        previousGrowth = SeaCreatureGrowth(73),
        previousBest = 70,
    )
}

@Preview
@Composable
private fun ChoiceExamResultViewPreview() {
    JellyTubeTheme { ChoiceExamResultView(data = previewData, onClickLeave = {}, sendIntent = {}) }
}

@Preview
@Composable
private fun ScoreViewPreview() {
    JellyTubeTheme { ScoreView(data = previewData) }
}
