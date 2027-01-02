package com.kintmin.presentation.ui.ear_training.training_track

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarLessonTrack
import com.kintmin.domain.ear_training.model.LessonProgress
import com.kintmin.domain.ear_training.rule.nextLessonOf
import com.kintmin.presentation.component.core.list.SectionHeader
import com.kintmin.presentation.component.core.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.ui.ear_training.training.COURSE_NAME
import com.kintmin.presentation.ui.ear_training.training.label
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
        val lessons = data.track.lessons
        val next = nextLessonOf(lessons, progresses)
        val layoutDirection = LocalLayoutDirection.current
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(
                start = innerPadding.calculateStartPadding(layoutDirection),
                top = innerPadding.calculateTopPadding(),
                end = innerPadding.calculateEndPadding(layoutDirection),
            ),
            contentPadding = PaddingValues(top = 8.dp, bottom = innerPadding.calculateBottomPadding() + 24.dp),
        ) {
            lessons.groupBy { it.stage }.forEach { (stage, lessonsInStage) ->
                item(key = stage) { SectionHeader(text = stageNameOf(stage)) }
                items(items = lessonsInStage, key = { it.name }) { lesson ->
                    TrackLessonRow(
                        lesson = lesson,
                        progress = progresses[lesson],
                        isNext = lesson == next,
                        onClick = { navigateToLesson(lesson) },
                    )
                }
            }
        }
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
