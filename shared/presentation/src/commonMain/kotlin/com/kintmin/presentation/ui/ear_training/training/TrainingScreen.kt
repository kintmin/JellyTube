package com.kintmin.presentation.ui.ear_training.training

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarLessonTrack
import com.kintmin.domain.ear_training.model.LessonProgress
import com.kintmin.presentation.component.core.card.CardRowDivider
import com.kintmin.presentation.component.core.card.CardRowGroup
import com.kintmin.presentation.component.core.card.CardValueRow
import com.kintmin.presentation.component.core.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.ui.ear_training.custom_practice_list.CUSTOM_PRACTICE_NAME
import com.kintmin.presentation.ui.ear_training.training.view.CourseTableView
import com.kintmin.presentation.ui.ear_training.training.view.LessonMarkSquare
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun TrainingScreen(
    navigateToBack: () -> Unit,
    navigateToTrack: (EarLessonTrack) -> Unit,
    navigateToExam: (stage: Int) -> Unit,
    navigateToCustomPracticeList: () -> Unit,
    navigateToStatistics: () -> Unit,
) {
    val viewModel = koinViewModel<TrainingViewModel>()
    val data by viewModel.uiState.collectAsStateWithLifecycle()
    TrainingScreen(
        navigateToBack = navigateToBack,
        navigateToTrack = navigateToTrack,
        navigateToExam = navigateToExam,
        navigateToCustomPracticeList = navigateToCustomPracticeList,
        navigateToStatistics = navigateToStatistics,
        data = data,
    )
}

@Composable
fun TrainingScreen(
    navigateToBack: () -> Unit,
    navigateToTrack: (EarLessonTrack) -> Unit,
    navigateToExam: (stage: Int) -> Unit,
    navigateToCustomPracticeList: () -> Unit,
    navigateToStatistics: () -> Unit,
    data: TrainingUiState,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { DetailTopAppBar(title = COURSE_NAME, onClickBack = navigateToBack) },
    ) { innerPadding ->
        val progresses = data.progresses ?: return@Scaffold
        val layoutDirection = LocalLayoutDirection.current
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    top = innerPadding.calculateTopPadding(),
                    end = innerPadding.calculateEndPadding(layoutDirection),
                )
                .verticalScroll(rememberScrollState())
                .padding(horizontal = screenHorizontalMargin),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            CourseSummary(modifier = Modifier.padding(top = 12.dp), passedCount = progresses.size)
            CourseTableView(
                progresses = progresses,
                examBests = data.examBests,
                onClickTrack = navigateToTrack,
                onClickExam = navigateToExam,
            )
            CardRowGroup {
                CardValueRow(
                    icon = Icons.Rounded.Tune,
                    title = CUSTOM_PRACTICE_NAME,
                    value = data.customPracticeCount.takeIf { it > 0 }?.let { "${it}개" },
                    onClick = navigateToCustomPracticeList,
                )
                CardRowDivider()
                CardValueRow(
                    icon = Icons.Rounded.BarChart,
                    title = "통계",
                    value = "무엇을 무엇으로 들었나",
                    onClick = navigateToStatistics,
                )
            }
            Spacer(Modifier.height(innerPadding.calculateBottomPadding() + 8.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CourseSummary(passedCount: Int, modifier: Modifier = Modifier) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = "${EarLesson.entries.size}과 중 ${passedCount}과 통과", style = MaterialTheme.typography.titleMedium)
        Row(modifier = Modifier.clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LessonMark.entries.forEach { mark ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    LessonMarkSquare(mark)
                    Text(text = mark.label, style = MaterialTheme.typography.labelMedium, color = JellyTubeTheme.colors.contentSubtle)
                }
            }
        }
    }
}

@Preview
@Composable
private fun TrainingScreenPreview() {
    JellyTubeTheme {
        TrainingScreen(
            navigateToBack = {},
            navigateToTrack = {},
            navigateToExam = {},
            navigateToCustomPracticeList = {},
            navigateToStatistics = {},
            data = TrainingUiState(
                progresses = mapOf(
                    EarLesson.INTERVAL_THIRD to LessonProgress(passedAtMillis = 0, reviewCount = 0, daysUntilReview = 0),
                    EarLesson.CHORD_TRIAD to LessonProgress(passedAtMillis = 1, reviewCount = 1, daysUntilReview = 3),
                ),
                examBests = mapOf(1 to 87),
                customPracticeCount = 1,
            ),
        )
    }
}

@Preview
@Composable
private fun CourseSummaryPreview() {
    JellyTubeTheme { CourseSummary(passedCount = 3) }
}
