package com.kintmin.presentation.ui.ear_training.training

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarLessonTrack
import com.kintmin.domain.ear_training.model.LessonProgress
import com.kintmin.presentation.component.core.card.CardRow
import com.kintmin.presentation.component.core.card.CardRowDivider
import com.kintmin.presentation.component.core.card.CardRowGroup
import com.kintmin.presentation.component.core.top_app_bar.DetailTopAppBar
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun TrainingScreen(navigateToBack: () -> Unit, navigateToTrack: (EarLessonTrack) -> Unit) {
    val viewModel = koinViewModel<TrainingViewModel>()
    val data by viewModel.uiState.collectAsStateWithLifecycle()
    TrainingScreen(navigateToBack = navigateToBack, navigateToTrack = navigateToTrack, data = data)
}

/** 배우는 갈래의 목록. 갈래마다의 과는 그 안에서 배우는 차례로 이어진다. */
@Composable
fun TrainingScreen(navigateToBack: () -> Unit, navigateToTrack: (EarLessonTrack) -> Unit, data: TrainingUiState) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { DetailTopAppBar(title = COURSE_NAME, onClickBack = navigateToBack) },
    ) { innerPadding ->
        val progresses = data.progresses ?: return@Scaffold
        val layoutDirection = LocalLayoutDirection.current
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    top = innerPadding.calculateTopPadding(),
                    end = innerPadding.calculateEndPadding(layoutDirection),
                )
                .verticalScroll(rememberScrollState())
                .padding(horizontal = screenHorizontalMargin)
                .padding(top = 8.dp, bottom = innerPadding.calculateBottomPadding() + 24.dp),
        ) {
            CardRowGroup {
                EarLessonTrack.entries.forEachIndexed { index, track ->
                    if (index > 0) CardRowDivider()
                    CardRow(
                        icon = track.icon,
                        title = track.label,
                        description = track.description,
                        value = passedTextOf(track.lessons, progresses),
                        onClick = { navigateToTrack(track) },
                    )
                }
            }
        }
    }
}

private val EarLessonTrack.icon: ImageVector
    get() = when (this) {
        EarLessonTrack.INTERVAL -> Icons.Rounded.Height
        EarLessonTrack.CHORD -> Icons.Rounded.Layers
        EarLessonTrack.DEGREE -> Icons.Rounded.Piano
        EarLessonTrack.HARMONY -> Icons.Rounded.Route
        EarLessonTrack.RHYTHM -> Icons.Rounded.GraphicEq
        EarLessonTrack.MELODY -> Icons.Rounded.ShowChart
    }

@Preview
@Composable
private fun TrainingScreenPreview() {
    JellyTubeTheme {
        TrainingScreen(
            navigateToBack = {},
            navigateToTrack = {},
            data = TrainingUiState(
                progresses = mapOf(
                    EarLesson.INTERVAL_THIRD to LessonProgress(passedAtMillis = 0, reviewCount = 0, daysUntilReview = 0),
                    EarLesson.CHORD_TRIAD to LessonProgress(passedAtMillis = 1, reviewCount = 1, daysUntilReview = 3),
                ),
            ),
        )
    }
}
