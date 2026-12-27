package com.kintmin.presentation.ui.ear_training.training

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.LessonProgress
import com.kintmin.domain.ear_training.model.Training
import com.kintmin.domain.ear_training.model.TrainingTask
import com.kintmin.presentation.component.core.card.NavigateCard
import com.kintmin.presentation.component.core.list.ActionRow
import com.kintmin.presentation.component.core.list.ActionRowNavigateIcon
import com.kintmin.presentation.component.core.list.SectionHeader
import com.kintmin.presentation.component.core.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.ui.ear_training.practice_room.PRACTICE_ROOM_NAME
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun TrainingScreen(
    navigateToBack: () -> Unit,
    navigateToDailyTask: (TrainingTask) -> Unit,
    navigateToWrongAnswerNote: () -> Unit,
    navigateToPracticeRoom: () -> Unit,
    navigateToLesson: (EarLesson) -> Unit,
) {
    val viewModel = koinViewModel<TrainingViewModel>()
    // 가려진 동안 날이 바뀌면 오늘 할 것이 달라진다. 다시 보일 때 새로 읽게 한다.
    val data by viewModel.uiState.collectAsStateWithLifecycle()
    TrainingScreen(
        navigateToBack = navigateToBack,
        navigateToDailyTask = navigateToDailyTask,
        navigateToWrongAnswerNote = navigateToWrongAnswerNote,
        navigateToPracticeRoom = navigateToPracticeRoom,
        navigateToLesson = navigateToLesson,
        data = data,
    )
}

@Composable
fun TrainingScreen(
    navigateToBack: () -> Unit,
    navigateToDailyTask: (TrainingTask) -> Unit,
    navigateToWrongAnswerNote: () -> Unit,
    navigateToPracticeRoom: () -> Unit,
    navigateToLesson: (EarLesson) -> Unit,
    data: TrainingUiState,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { DetailTopAppBar(title = "트레이닝", onClickBack = navigateToBack) },
    ) { innerPadding ->
        val training = data.training ?: return@Scaffold
        val layoutDirection = LocalLayoutDirection.current
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(
                start = innerPadding.calculateStartPadding(layoutDirection),
                top = innerPadding.calculateTopPadding(),
                end = innerPadding.calculateEndPadding(layoutDirection),
            ),
            contentPadding = PaddingValues(top = 8.dp, bottom = innerPadding.calculateBottomPadding() + 24.dp),
        ) {
            item(key = "daily") { DailyTraining(tasks = training.dailyTasks, onClickTask = navigateToDailyTask) }
            item(key = "note") {
                ActionRow(
                    modifier = Modifier.padding(top = 8.dp),
                    icon = Icons.Rounded.EditNote,
                    title = "오답노트",
                    description = training.confusedPairs.size.let { if (it == 0) "비어 있습니다" else "헷갈린 짝 ${it}개" },
                    onClick = navigateToWrongAnswerNote,
                    trailing = { ActionRowNavigateIcon(contentDescription = null) },
                )
            }
            item(key = "room") {
                ActionRow(
                    icon = Icons.Rounded.Piano,
                    title = PRACTICE_ROOM_NAME,
                    description = "연습을 직접 만들고, 시험을 보고, 통계를 봅니다",
                    onClick = navigateToPracticeRoom,
                    trailing = { ActionRowNavigateIcon(contentDescription = null) },
                )
            }
            EarLesson.entries.groupBy { it.stage }.forEach { (stage, lessons) ->
                item(key = stage) {
                    StageHeader(stage = stage, lessonCount = lessons.size, passedCount = lessons.count { it in training.progresses })
                }
                items(items = lessons, key = { it.name }) { lesson ->
                    LessonRow(lesson = lesson, progress = training.progresses[lesson], onClick = { navigateToLesson(lesson) })
                }
            }
        }
    }
}

@Composable
private fun DailyTraining(tasks: List<TrainingTask>, onClickTask: (TrainingTask) -> Unit) {
    Column(modifier = Modifier.padding(horizontal = screenHorizontalMargin)) {
        if (tasks.isEmpty()) {
            Text(
                modifier = Modifier.padding(vertical = 8.dp),
                text = "오늘 할 연습이 남아 있지 않습니다. 더 하고 싶으면 아래에서 골라 보세요.",
                style = MaterialTheme.typography.bodyLarge,
            )
        } else {
            NavigateCard(
                icon = Icons.Rounded.PlayArrow,
                title = "오늘의 연습",
                description = tasks.joinToString("\n") { "${it.kindName}: ${it.title}" },
                onClick = { onClickTask(tasks.first()) },
            )
        }
    }
}

@Composable
private fun StageHeader(stage: Int, lessonCount: Int, passedCount: Int) {
    Column {
        SectionHeader(text = "${stage}단계, ${lessonCount}과 중 ${passedCount}과 통과", showDivider = true)
        Text(
            modifier = Modifier.padding(horizontal = screenHorizontalMargin).padding(bottom = 4.dp),
            text = stageGoalOf(stage),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun LessonRow(lesson: EarLesson, progress: LessonProgress?, onClick: () -> Unit) {
    val reviewText = progress?.let { it.daysUntilReview?.let { days -> "${dayTextOf(days)} 복습" } ?: "복습까지 마침" }
    ActionRow(
        modifier = Modifier.semantics { stateDescription = if (progress == null) "통과하지 않음" else "통과함" },
        icon = if (progress == null) Icons.Rounded.RadioButtonUnchecked else Icons.Rounded.CheckCircle,
        title = lesson.text.title,
        description = listOfNotNull(lesson.track.label, reviewText).joinToString(),
        onClick = onClick,
        trailing = { ActionRowNavigateIcon(contentDescription = null) },
    )
}

@Preview
@Composable
private fun TrainingScreenPreview() {
    JellyTubeTheme {
        TrainingScreen(
            navigateToBack = {},
            navigateToDailyTask = {},
            navigateToWrongAnswerNote = {},
            navigateToPracticeRoom = {},
            navigateToLesson = {},
            data = TrainingUiState(
                Training(
                    progresses = mapOf(
                        EarLesson.INTERVAL_THIRD to LessonProgress(passedAtMillis = 0, reviewCount = 0, daysUntilReview = 0),
                        EarLesson.CHORD_TRIAD to LessonProgress(passedAtMillis = 0, reviewCount = 1, daysUntilReview = 3),
                    ),
                    confusedPairs = emptyList(),
                    dailyTasks = listOf(TrainingTask.Review(EarLesson.INTERVAL_THIRD), TrainingTask.Lesson(EarLesson.INTERVAL_FIFTH)),
                ),
            ),
        )
    }
}

@Preview
@Composable
private fun DailyTrainingPreview() {
    JellyTubeTheme { DailyTraining(tasks = emptyList(), onClickTask = {}) }
}

@Preview
@Composable
private fun StageHeaderPreview() {
    JellyTubeTheme { StageHeader(stage = 1, lessonCount = 7, passedCount = 2) }
}

@Preview
@Composable
private fun LessonRowPreview() {
    JellyTubeTheme { LessonRow(lesson = EarLesson.INTERVAL_THIRD, progress = null, onClick = {}) }
}
