package com.kintmin.presentation.ui.ear_training.absolute_pitch

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.ear_training.rule.absolutePitchQuestions
import com.kintmin.domain.ear_training.rule.absolutePitchVerdictOf
import com.kintmin.presentation.component.core.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.ui.ear_training.common.ResultActionBar

@Composable
internal fun AbsolutePitchResultView(data: AbsolutePitchUiState, onClickLeave: () -> Unit, onClickRestart: () -> Unit) {
    val verdict = absolutePitchVerdictOf(data.hitCount)
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { DetailTopAppBar(title = ABSOLUTE_PITCH_NAME, onClickBack = onClickLeave) },
        bottomBar = {
            ResultActionBar(secondaryText = "한 번 더", onClickSecondary = onClickRestart, primaryText = "마치기", onClickPrimary = onClickLeave)
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .padding(horizontal = screenHorizontalMargin, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                modifier = Modifier.semantics { heading() },
                text = verdict.title,
                style = MaterialTheme.typography.headlineMedium.copy(lineBreak = LineBreak.Heading),
            )
            Text(text = data.scoreText, style = MaterialTheme.typography.titleMedium)
            Text(text = verdict.description, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = "문제가 ${data.questions.size}개뿐이니 재미로만 봐 주세요.",
                style = MaterialTheme.typography.bodyMedium,
                color = JellyTubeTheme.colors.contentMuted,
            )
        }
    }
}

@Preview
@Composable
private fun AbsolutePitchResultViewPreview() {
    val questions = absolutePitchQuestions()
    JellyTubeTheme {
        AbsolutePitchResultView(
            data = AbsolutePitchUiState(questions, isStarted = true, answers = questions.map { (it.answer.single() + 1) % questions.size }),
            onClickLeave = {},
            onClickRestart = {},
        )
    }
}
