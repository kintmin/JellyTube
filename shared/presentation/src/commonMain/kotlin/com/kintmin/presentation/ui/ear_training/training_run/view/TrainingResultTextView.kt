package com.kintmin.presentation.ui.ear_training.training_run.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.ear_training.model.Training
import com.kintmin.domain.ear_training.model.TrainingTask
import com.kintmin.domain.ear_training.rule.TrainingRun
import com.kintmin.presentation.ui.ear_training.common.GrownLengthView
import com.kintmin.presentation.ui.ear_training.common.MissedSound
import com.kintmin.presentation.ui.ear_training.common.MissedSoundsView
import com.kintmin.presentation.ui.ear_training.common.NewBadgesView
import com.kintmin.presentation.ui.ear_training.common.NotedRow
import com.kintmin.presentation.ui.ear_training.common.previewMissedSounds
import com.kintmin.presentation.ui.ear_training.training.kindName
import com.kintmin.presentation.ui.ear_training.training.title
import com.kintmin.presentation.ui.ear_training.training_run.TrainingRunUiState
import com.kintmin.presentation.ui.ear_training.training_run.resultTextIn

@Composable
internal fun TrainingResultTextView(
    data: TrainingRunUiState,
    training: Training,
    onClickMissedSound: (MissedSound) -> Unit,
    onClickNote: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val text = data.resultTextIn(training)
    val previous = data.previousGrowth
    val growth = data.growth
    Column(
        modifier = modifier.padding(horizontal = screenHorizontalMargin),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(modifier = Modifier.semantics { heading() }, text = text.title, style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "${data.run.results.size}문제 중 ${data.run.results.count { it }}개를 맞혔습니다.",
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(text = text.description, style = MaterialTheme.typography.bodyLarge, color = JellyTubeTheme.colors.contentSubtle)
            if (data.isDaily) {
                Text(
                    text = data.nextTask?.let { "다음 연습은 ${it.kindName}, ${it.title}입니다." } ?: "오늘의 연습을 모두 마쳤습니다.",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
        if (previous != null && growth != null && growth != previous) GrownLengthView(previous = previous, growth = growth)
        if (data.newBadges.isNotEmpty()) NewBadgesView(badges = data.newBadges)
        if (data.misses.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MissedSoundsView(
                    title = "이번에 틀린 소리",
                    misses = data.mostMissed,
                    playing = data.playingMiss,
                    onClickSound = onClickMissedSound,
                )
                if (data.isNoted) {
                    NotedRow {
                        OutlinedButton(
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = JellyTubeButtonColors.secondary(),
                            onClick = onClickNote,
                        ) {
                            Text("풀어 보기")
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun TrainingResultTextViewPreview() {
    JellyTubeTheme {
        TrainingResultTextView(
            data = TrainingRunUiState(
                run = TrainingRun(TrainingTask.Lesson(EarLesson.INTERVAL_THIRD), List(20) { it % 3 != 0 }),
                isDaily = true,
                startedAtMillis = 0,
                previousGrowth = SeaCreatureGrowth(73),
                misses = listOf(previewMissedSounds),
            ),
            training = Training(progresses = emptyMap(), confusedPairs = emptyList(), dailyTasks = emptyList(), doneDailyTaskCount = 1),
            onClickMissedSound = {},
            onClickNote = {},
        )
    }
}
