package com.kintmin.presentation.ui.main.music_lab

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.LessonProgress
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.ear_training.model.Training
import com.kintmin.domain.ear_training.model.TrainingTask
import com.kintmin.presentation.component.core.card.CardRow
import com.kintmin.presentation.component.core.card.CardRowDivider
import com.kintmin.presentation.component.core.card.CardRowGroup
import com.kintmin.presentation.layout.SideColumnWidth
import com.kintmin.presentation.layout.isLandscapeWindow
import com.kintmin.presentation.ui.ear_training.absolute_pitch.ABSOLUTE_PITCH_NAME
import com.kintmin.presentation.ui.ear_training.exam_and_practice.EXAM_AND_PRACTICE_NAME
import com.kintmin.presentation.ui.ear_training.training.COURSE_NAME
import org.koin.compose.viewmodel.koinViewModel

private val CARD_GAP = 12.dp

@Composable
fun MusicLabView(
    navigateToSeaCreature: (SeaCreatureGrowth) -> Unit,
    navigateToArcade: () -> Unit,
    navigateToArcadeRun: () -> Unit,
    navigateToAbsolutePitch: () -> Unit,
    navigateToDailyTask: (TrainingTask) -> Unit,
    navigateToTraining: () -> Unit,
    navigateToWrongAnswerNote: () -> Unit,
    navigateToExamAndPractice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = koinViewModel<MusicLabViewModel>()
    // 가려진 동안 날이 바뀌면 오늘 할 연습이 달라진다. 다시 보일 때 새로 읽게 한다.
    val data by viewModel.uiState.collectAsStateWithLifecycle()
    MusicLabView(
        modifier = modifier,
        data = data,
        navigateToSeaCreature = navigateToSeaCreature,
        navigateToArcade = navigateToArcade,
        navigateToArcadeRun = navigateToArcadeRun,
        navigateToAbsolutePitch = navigateToAbsolutePitch,
        navigateToDailyTask = navigateToDailyTask,
        navigateToTraining = navigateToTraining,
        navigateToWrongAnswerNote = navigateToWrongAnswerNote,
        navigateToExamAndPractice = navigateToExamAndPractice,
    )
}

@Composable
fun MusicLabView(
    data: MusicLabUiState,
    navigateToSeaCreature: (SeaCreatureGrowth) -> Unit,
    navigateToArcade: () -> Unit,
    navigateToArcadeRun: () -> Unit,
    navigateToAbsolutePitch: () -> Unit,
    navigateToDailyTask: (TrainingTask) -> Unit,
    navigateToTraining: () -> Unit,
    navigateToWrongAnswerNote: () -> Unit,
    navigateToExamAndPractice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentModifier = modifier
        .verticalScroll(rememberScrollState())
        .padding(horizontal = screenHorizontalMargin)
        .padding(top = 8.dp, bottom = 24.dp)
    val seaCreature = @Composable { cardModifier: Modifier ->
        SeaCreatureCard(
            modifier = cardModifier,
            growth = data.growth,
            streak = data.achievements?.streak,
            onClick = navigateToSeaCreature,
        )
    }
    val places = @Composable {
        PlayGroup(
            arcadeBest = data.arcadeBest,
            onClickStart = navigateToArcadeRun,
            onClickGames = navigateToArcade,
            onClickAbsolutePitch = navigateToAbsolutePitch,
        )
        StudyGroup(
            training = data.training,
            onClickTask = navigateToDailyTask,
            onClickCourse = navigateToTraining,
            onClickNote = navigateToWrongAnswerNote,
        )
        CardRowGroup { CardRow(icon = Icons.Rounded.Quiz, title = EXAM_AND_PRACTICE_NAME, onClick = navigateToExamAndPractice) }
    }
    if (isLandscapeWindow()) {
        Row(modifier = contentModifier, horizontalArrangement = Arrangement.spacedBy(CARD_GAP)) {
            seaCreature(Modifier.width(SideColumnWidth))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(CARD_GAP)) { places() }
        }
    } else {
        Column(modifier = contentModifier, verticalArrangement = Arrangement.spacedBy(CARD_GAP)) {
            seaCreature(Modifier.fillMaxWidth())
            places()
        }
    }
}

@Composable
private fun PlayGroup(arcadeBest: Int?, onClickStart: () -> Unit, onClickGames: () -> Unit, onClickAbsolutePitch: () -> Unit) {
    CardRowGroup {
        PlayStartRow(title = "아케이드", description = arcadeDescriptionOf(arcadeBest), onClick = onClickStart)
        CardRow(icon = Icons.Rounded.GridView, title = "하나만 골라서", onClick = onClickGames)
        CardRowDivider()
        CardRow(icon = Icons.Rounded.MusicNote, title = ABSOLUTE_PITCH_NAME, onClick = onClickAbsolutePitch)
    }
}

/** 아직 읽지 못했으면([training] 이 null) 줄만 비워 둔다. */
@Composable
private fun StudyGroup(
    training: Training?,
    onClickTask: (TrainingTask) -> Unit,
    onClickCourse: () -> Unit,
    onClickNote: () -> Unit,
) {
    val nextTask = training?.dailyTasks?.firstOrNull()
    CardRowGroup {
        StudyStartRow(
            title = "트레이닝",
            description = training?.startText.orEmpty(),
            more = training?.moreText,
            onClick = nextTask?.let { { onClickTask(it) } },
        )
        CardRowDivider()
        CardRow(icon = Icons.AutoMirrored.Rounded.MenuBook, title = COURSE_NAME, value = training?.courseText, onClick = onClickCourse)
        CardRowDivider()
        CardRow(icon = Icons.Rounded.EditNote, title = "오답노트", value = training?.noteText, onClick = onClickNote)
    }
}

private val previewTraining = Training(
    progresses = mapOf(EarLesson.INTERVAL_THIRD to LessonProgress(passedAtMillis = 0, reviewCount = 0, daysUntilReview = 0)),
    confusedPairs = emptyList(),
    dailyTasks = listOf(TrainingTask.Review(EarLesson.INTERVAL_THIRD), TrainingTask.Lesson(EarLesson.INTERVAL_FIFTH)),
    doneDailyTaskCount = 0,
)

@Preview
@Composable
private fun MusicLabViewPreview() {
    JellyTubeTheme {
        MusicLabView(
            data = MusicLabUiState(growth = SeaCreatureGrowth(lengthMillimeters = 231), arcadeBest = 12, training = previewTraining),
            navigateToSeaCreature = {},
            navigateToArcade = {},
            navigateToArcadeRun = {},
            navigateToAbsolutePitch = {},
            navigateToDailyTask = {},
            navigateToTraining = {},
            navigateToWrongAnswerNote = {},
            navigateToExamAndPractice = {},
        )
    }
}

@Preview
@Composable
private fun PlayGroupPreview() {
    JellyTubeTheme { PlayGroup(arcadeBest = null, onClickStart = {}, onClickGames = {}, onClickAbsolutePitch = {}) }
}

@Preview
@Composable
private fun StudyGroupPreview() {
    JellyTubeTheme { StudyGroup(training = previewTraining, onClickTask = {}, onClickCourse = {}, onClickNote = {}) }
}
