package com.kintmin.presentation.ui.ear_training.training_track

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarLessonTrack
import com.kintmin.domain.ear_training.model.LessonProgress
import com.kintmin.presentation.component.core.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.ui.ear_training.training.COURSE_NAME
import com.kintmin.presentation.ui.ear_training.training.description
import com.kintmin.presentation.ui.ear_training.training.label
import com.kintmin.presentation.ui.ear_training.training.lessonMarksOf
import com.kintmin.presentation.ui.ear_training.training.passedTextOf
import com.kintmin.presentation.ui.ear_training.training.rcmRangeOf
import com.kintmin.presentation.ui.ear_training.training.stageNameOf
import com.kintmin.presentation.ui.ear_training.training_track.view.TrackLessonRow
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun TrainingTrackScreen(navigateToBack: () -> Unit, navigateToLesson: (EarLesson) -> Unit) {
    val viewModel = koinViewModel<TrainingTrackViewModel>()
    // 가려진 동안 날이 바뀌면 복습까지 남은 날이 달라진다. 다시 보일 때 새로 읽게 한다.
    val data by viewModel.uiState.collectAsStateWithLifecycle()
    TrainingTrackScreen(navigateToBack = navigateToBack, navigateToLesson = navigateToLesson, data = data)
}

/** 한 갈래의 과를 배우는 차례로 이어 놓은 길. */
@Composable
fun TrainingTrackScreen(navigateToBack: () -> Unit, navigateToLesson: (EarLesson) -> Unit, data: TrainingTrackUiState) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { DetailTopAppBar(title = data.track.label, overline = COURSE_NAME, onClickBack = navigateToBack) },
    ) { innerPadding ->
        val progresses = data.progresses ?: return@Scaffold
        val marks = lessonMarksOf(data.track, progresses)
        val layoutDirection = LocalLayoutDirection.current
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(
                start = innerPadding.calculateStartPadding(layoutDirection),
                top = innerPadding.calculateTopPadding(),
                end = innerPadding.calculateEndPadding(layoutDirection),
            ),
            contentPadding = PaddingValues(top = 12.dp, bottom = innerPadding.calculateBottomPadding() + 24.dp),
        ) {
            item(key = "summary") {
                Column(modifier = Modifier.padding(horizontal = screenHorizontalMargin), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(text = data.track.description, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = passedTextOf(marks.values),
                        style = MaterialTheme.typography.labelLarge,
                        color = JellyTubeTheme.colors.contentMuted,
                    )
                }
            }
            marks.entries.groupBy { it.key.stage }.forEach { (stage, lessons) ->
                item(key = stage) { StageHeader(stage) }
                items(items = lessons, key = { it.key.name }) { (lesson, mark) ->
                    TrackLessonRow(
                        lesson = lesson,
                        mark = mark,
                        progress = progresses[lesson],
                        onClick = { navigateToLesson(lesson) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StageHeader(stage: Int) {
    FlowRow(
        modifier = Modifier.padding(horizontal = screenHorizontalMargin).padding(top = 20.dp, bottom = 4.dp).semantics { heading() },
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(modifier = Modifier.alignByBaseline(), text = stageNameOf(stage), style = MaterialTheme.typography.titleMedium)
        Text(
            modifier = Modifier.alignByBaseline(),
            text = "RCM ${rcmRangeOf(stage)}단계 수준",
            style = MaterialTheme.typography.labelMedium,
            color = JellyTubeTheme.colors.contentMuted,
        )
    }
}

@Preview
@Composable
private fun TrainingTrackScreenPreview() {
    JellyTubeTheme {
        TrainingTrackScreen(
            navigateToBack = {},
            navigateToLesson = {},
            data = TrainingTrackUiState(
                track = EarLessonTrack.INTERVAL,
                progresses = mapOf(EarLesson.INTERVAL_THIRD to LessonProgress(passedAtMillis = 0, reviewCount = 0, daysUntilReview = 0)),
            ),
        )
    }
}

@Preview
@Composable
private fun StageHeaderPreview() {
    JellyTubeTheme { StageHeader(stage = 1) }
}
