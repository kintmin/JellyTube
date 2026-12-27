package com.kintmin.presentation.ui.ear_training.training_run.view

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
import com.kintmin.domain.ear_training.model.ConfusedPair
import com.kintmin.domain.ear_training.model.EarInterval
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.ear_training.model.Training
import com.kintmin.domain.ear_training.model.TrainingTask
import com.kintmin.domain.ear_training.rule.TrainingRun
import com.kintmin.presentation.component.sea_creature.SeaCreatureStatus
import com.kintmin.presentation.extension.lengthText
import com.kintmin.presentation.ui.ear_training.common.NewBadgesView
import com.kintmin.presentation.ui.ear_training.training.kindName
import com.kintmin.presentation.ui.ear_training.training.title
import com.kintmin.presentation.ui.ear_training.training_run.TrainingRunUiState
import com.kintmin.presentation.ui.ear_training.training_run.confusedTitlesIn
import com.kintmin.presentation.ui.ear_training.training_run.resultTextIn

/** 기준을 넘었는지와 다음에 할 것, 자란 길이, 새로 받은 뱃지, 오답노트에 새로 담은 짝. */
@Composable
internal fun TrainingResultTextView(data: TrainingRunUiState, training: Training, modifier: Modifier = Modifier) {
    val text = data.resultTextIn(training)
    val previous = data.previousGrowth
    val growth = data.growth
    val confusedTitles = data.confusedTitlesIn(training)
    Column(
        modifier = modifier.padding(horizontal = screenHorizontalMargin),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(modifier = Modifier.semantics { heading() }, text = text.title, style = MaterialTheme.typography.headlineSmall)
            Text(text = text.description, style = MaterialTheme.typography.bodyLarge, color = JellyTubeTheme.colors.contentSubtle)
            if (data.isDaily) {
                Text(
                    text = data.nextTask?.let { "다음 연습은 ${it.kindName}, ${it.title}입니다." } ?: "오늘의 연습을 모두 마쳤습니다.",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
        if (previous != null && growth != null && growth != previous) {
            val grown = lengthText(growth.lengthMillimeters - previous.lengthMillimeters)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (growth.creature == previous.creature) "이번에 $grown 자랐습니다" else "$grown 자라 새로운 생물을 만났습니다",
                    style = MaterialTheme.typography.titleMedium,
                )
                SeaCreatureStatus(growth = growth)
            }
        }
        if (data.newBadges.isNotEmpty()) NewBadgesView(badges = data.newBadges)
        if (confusedTitles.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text = "이번에 헷갈려 오답노트에 담은 소리", style = MaterialTheme.typography.titleMedium)
                confusedTitles.forEach {
                    Text(text = it, style = MaterialTheme.typography.bodyLarge, color = JellyTubeTheme.colors.contentSubtle)
                }
            }
        }
    }
}

@Preview
@Composable
private fun TrainingResultTextViewPreview() {
    val lesson = EarLesson.INTERVAL_THIRD
    JellyTubeTheme {
        TrainingResultTextView(
            data = TrainingRunUiState(
                run = TrainingRun(TrainingTask.Lesson(lesson), List(20) { it % 3 != 0 }),
                isDaily = true,
                startedAtMillis = 0,
                previousGrowth = SeaCreatureGrowth(73),
            ),
            training = Training(
                progresses = emptyMap(),
                confusedPairs = listOf(
                    ConfusedPair(
                        lesson = lesson,
                        choices = listOf(EarInterval.MINOR_THIRD.name, EarInterval.MAJOR_THIRD.name),
                        missCounts = mapOf(EarInterval.MAJOR_THIRD.name to 7),
                        solvedDayCount = 0,
                        lastMissedAtMillis = 1,
                    ),
                ),
                dailyTasks = emptyList(),
            ),
        )
    }
}
