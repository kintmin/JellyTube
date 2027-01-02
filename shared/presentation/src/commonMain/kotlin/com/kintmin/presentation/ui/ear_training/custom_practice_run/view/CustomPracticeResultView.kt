package com.kintmin.presentation.ui.ear_training.custom_practice_run.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.ear_training.model.CueSound
import com.kintmin.domain.ear_training.model.CustomPractice
import com.kintmin.domain.ear_training.model.EarInterval
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.ear_training.model.SoundKind
import com.kintmin.domain.ear_training.rule.questions
import com.kintmin.presentation.ui.ear_training.common.EarResultScaffold
import com.kintmin.presentation.ui.ear_training.common.NewBadgesView
import com.kintmin.presentation.ui.ear_training.common.ResultActionBar
import com.kintmin.presentation.ui.ear_training.custom_practice_run.CustomPracticeRunUiState
import com.kintmin.presentation.ui.ear_training.custom_practice_run.CustomPracticeRunUiState.HeardSound
import com.kintmin.presentation.ui.ear_training.custom_practice_run.missTexts
import com.kintmin.presentation.ui.ear_training.custom_practice_run.resultTitle

@Composable
internal fun CustomPracticeResultView(
    data: CustomPracticeRunUiState,
    onStartScene: (CueSound) -> Unit,
    onClickLeave: () -> Unit,
    onClickRestart: () -> Unit,
) {
    EarResultScaffold(
        growth = data.growth,
        timeline = remember(data.previousGrowth, data.answers) { data.growthTimeline },
        onStartScene = onStartScene,
        bottomBar = {
            ResultActionBar(
                secondaryText = "한 번 더",
                onClickSecondary = onClickRestart,
                primaryText = "마치기",
                onClickPrimary = onClickLeave,
            )
        },
        content = { modifier -> CustomPracticeResultTextView(modifier = modifier, data = data) },
    )
}

@Composable
private fun CustomPracticeResultTextView(data: CustomPracticeRunUiState, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = screenHorizontalMargin),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Text(modifier = Modifier.semantics { heading() }, text = data.resultTitle, style = MaterialTheme.typography.headlineSmall)
        if (data.newBadges.isNotEmpty()) NewBadgesView(badges = data.newBadges)
        if (data.missTexts.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text = "이번에 자주 헷갈린 소리", style = MaterialTheme.typography.titleMedium)
                data.missTexts.forEach {
                    Text(text = it, style = MaterialTheme.typography.bodyLarge, color = JellyTubeTheme.colors.contentSubtle)
                }
            }
        }
    }
}

private val previewData = CustomPracticeRunUiState(
    practice = CustomPractice(
        createdAtMillis = 0,
        name = "연습 1",
        questions = SoundKind.INTERVAL.questions,
        listenLimit = null,
        questionCount = 10,
    ),
    startedAtMillis = 0,
    previousGrowth = SeaCreatureGrowth(73),
    answers = List(8) { HeardSound(EarInterval.PERFECT_FOURTH.name, EarInterval.PERFECT_FOURTH.name) } +
        List(2) { HeardSound(EarInterval.PERFECT_FOURTH.name, EarInterval.PERFECT_FIFTH.name) },
    isFinished = true,
)

@Preview
@Composable
private fun CustomPracticeResultViewPreview() {
    JellyTubeTheme { CustomPracticeResultView(data = previewData, onStartScene = {}, onClickLeave = {}, onClickRestart = {}) }
}

@Preview
@Composable
private fun CustomPracticeResultTextViewPreview() {
    JellyTubeTheme { CustomPracticeResultTextView(data = previewData) }
}
