package com.kintmin.presentation.ui.ear_training.lesson

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.TrainingTask
import com.kintmin.presentation.component.core.BottomActionBar
import com.kintmin.presentation.component.core.BottomActionButton
import com.kintmin.presentation.component.core.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.layout.SideColumnWidth
import com.kintmin.presentation.layout.isLandscapeWindow
import com.kintmin.presentation.ui.ear_training.lesson.view.LessonInfoView
import com.kintmin.presentation.ui.ear_training.lesson.view.LessonSoundsView
import com.kintmin.presentation.ui.ear_training.lesson.view.hasSounds
import com.kintmin.presentation.ui.ear_training.training.label
import com.kintmin.presentation.ui.ear_training.training.stageNameOf
import com.kintmin.presentation.ui.ear_training.training.text
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun LessonScreen(navigateToBack: () -> Unit, navigateToRun: (TrainingTask) -> Unit) {
    val viewModel = koinViewModel<LessonViewModel>()
    val data by viewModel.uiState.collectAsState()
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.sendIntent(LessonIntent.OnStop) }
    LessonScreen(
        navigateToBack = navigateToBack,
        navigateToRun = {
            viewModel.sendIntent(LessonIntent.OnStop)
            navigateToRun(it)
        },
        data = data,
        sendIntent = viewModel::sendIntent,
    )
}

@Composable
fun LessonScreen(
    navigateToBack: () -> Unit,
    navigateToRun: (TrainingTask) -> Unit,
    data: LessonUiState,
    sendIntent: (LessonIntent) -> Unit,
) {
    val lesson = data.lesson
    // 들어 볼 소리가 없으면 나눌 것이 없다.
    val isSideBySide = isLandscapeWindow() && lesson.hasSounds
    val topBar = @Composable {
        DetailTopAppBar(
            title = lesson.text.title,
            overline = "${stageNameOf(lesson.stage)} ${lesson.track.label}",
            onClickBack = navigateToBack,
        )
    }
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { if (!isSideBySide) topBar() },
        bottomBar = {
            val isReview = data.progress?.isReviewDue == true
            BottomActionBar {
                BottomActionButton(
                    text = when {
                        isReview -> "복습 시작"
                        data.progress != null -> "다시 연습"
                        else -> "연습 시작"
                    },
                    onClick = { navigateToRun(if (isReview) TrainingTask.Review(lesson) else TrainingTask.Lesson(lesson)) },
                )
            }
        },
    ) { innerPadding ->
        val layoutDirection = LocalLayoutDirection.current
        val contentModifier = Modifier.fillMaxSize().padding(
            start = innerPadding.calculateStartPadding(layoutDirection),
            top = innerPadding.calculateTopPadding(),
            end = innerPadding.calculateEndPadding(layoutDirection),
        )
        val sectionModifier = Modifier.padding(horizontal = screenHorizontalMargin, vertical = 8.dp)
        val bottomSpace = @Composable { Spacer(Modifier.height(innerPadding.calculateBottomPadding())) }
        if (isSideBySide) {
            Row(modifier = contentModifier) {
                Column(modifier = Modifier.width(SideColumnWidth).fillMaxHeight()) {
                    topBar()
                    Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                        LessonInfoView(modifier = sectionModifier, lesson = lesson, progress = data.progress)
                        bottomSpace()
                    }
                }
                Column(modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                    LessonSoundsView(modifier = sectionModifier, data = data, sendIntent = sendIntent)
                    bottomSpace()
                }
            }
        } else {
            Column(modifier = contentModifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LessonInfoView(modifier = sectionModifier, lesson = lesson, progress = data.progress)
                LessonSoundsView(modifier = sectionModifier, data = data, sendIntent = sendIntent)
                bottomSpace()
            }
        }
    }
}

@Preview
@Composable
private fun LessonScreenPreview() {
    JellyTubeTheme {
        LessonScreen(navigateToBack = {}, navigateToRun = {}, data = LessonUiState(EarLesson.INTERVAL_FIFTH), sendIntent = {})
    }
}
