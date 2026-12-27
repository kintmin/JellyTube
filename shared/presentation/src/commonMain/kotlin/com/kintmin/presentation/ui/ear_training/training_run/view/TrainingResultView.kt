package com.kintmin.presentation.ui.ear_training.training_run.view

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.LessonProgress
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.ear_training.model.Training
import com.kintmin.domain.ear_training.model.TrainingTask
import com.kintmin.domain.ear_training.rule.TrainingRun
import com.kintmin.presentation.component.sea_creature.SeaCreatureTank
import com.kintmin.presentation.layout.isLandscapeWindow
import com.kintmin.presentation.platform.screen.windowSize
import com.kintmin.presentation.ui.ear_training.common.SeaEdge
import com.kintmin.presentation.ui.ear_training.common.fadeInto
import com.kintmin.presentation.ui.ear_training.common.shadeTop
import com.kintmin.presentation.ui.ear_training.training_run.TrainingRunUiState

/** 세로에서 바다가 차지하는 창 높이의 몫. 더 크면 통과했는지가 첫 화면에서 밀려난다. */
private const val SEA_HEIGHT_RATIO = .4f

/** 다 풀고 난 뒤. 기준을 넘었는지, 바다 생물이 얼마나 자랐는지, 무엇을 헷갈렸는지 보여 준다. */
@Composable
internal fun TrainingResultView(
    data: TrainingRunUiState,
    training: Training,
    onClickLeave: () -> Unit,
    onClickNext: (TrainingTask) -> Unit,
    onClickRestart: () -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            TrainingResultActionBar(
                isDaily = data.isDaily,
                nextTask = data.nextTask,
                onClickLeave = onClickLeave,
                onClickNext = onClickNext,
                onClickRestart = onClickRestart,
            )
        },
    ) { innerPadding ->
        val growth = data.growth
        val statusBarHeight = innerPadding.calculateTopPadding()
        val bottomSpace = @Composable { Spacer(Modifier.height(innerPadding.calculateBottomPadding())) }
        if (isLandscapeWindow()) {
            Row(modifier = Modifier.fillMaxSize().padding(end = innerPadding.calculateEndPadding(LocalLayoutDirection.current))) {
                if (growth != null) {
                    ResultSea(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        growth = growth,
                        edge = SeaEdge.END,
                        contentPadding = PaddingValues(start = 24.dp, top = statusBarHeight, end = 48.dp),
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(top = statusBarHeight)
                        .verticalScroll(rememberScrollState()),
                ) {
                    TrainingResultTextView(modifier = Modifier.padding(top = 16.dp), data = data, training = training)
                    bottomSpace()
                }
            }
        } else {
            val seaHeight = with(LocalDensity.current) { (windowSize().height * SEA_HEIGHT_RATIO).toDp() }
            val scrollState = rememberScrollState()
            val background = MaterialTheme.colorScheme.background
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    // 올린 글이 상태 표시줄의 아이콘과 겹치지 않게 덮는다.
                    .drawWithContent {
                        drawContent()
                        val progress = (scrollState.value / seaHeight.toPx()).coerceAtMost(1f)
                        drawRect(color = background, size = size.copy(height = statusBarHeight.toPx()), alpha = progress)
                    }
                    .verticalScroll(scrollState),
            ) {
                if (growth != null) {
                    ResultSea(
                        modifier = Modifier.fillMaxWidth().height(seaHeight),
                        growth = growth,
                        edge = SeaEdge.BOTTOM,
                        contentPadding = PaddingValues(start = 12.dp, top = statusBarHeight, end = 12.dp, bottom = seaHeight * .16f),
                    )
                }
                TrainingResultTextView(data = data, training = training)
                bottomSpace()
            }
        }
    }
}

@Composable
private fun ResultSea(growth: SeaCreatureGrowth, edge: SeaEdge, contentPadding: PaddingValues, modifier: Modifier = Modifier) {
    SeaCreatureTank(
        modifier = modifier
            .shadeTop(JellyTubeTheme.colors.overlayScrimSoft, contentPadding.calculateTopPadding())
            .fadeInto(MaterialTheme.colorScheme.background, edge),
        growth = growth,
        contentPadding = contentPadding,
    )
}

@Preview
@Composable
private fun TrainingResultViewPreview() {
    val lesson = EarLesson.INTERVAL_FIFTH
    JellyTubeTheme {
        TrainingResultView(
            data = TrainingRunUiState(
                run = TrainingRun(TrainingTask.Lesson(lesson), List(TrainingRun.SHORT_RUN_COUNT + 9) { it != 7 }),
                isDaily = false,
                startedAtMillis = 0,
                previousGrowth = SeaCreatureGrowth(140),
            ),
            training = Training(
                progresses = mapOf(lesson to LessonProgress(passedAtMillis = 1, reviewCount = 0, daysUntilReview = 1)),
                confusedPairs = emptyList(),
                dailyTasks = emptyList(),
            ),
            onClickLeave = {},
            onClickNext = {},
            onClickRestart = {},
        )
    }
}

@Preview
@Composable
private fun ResultSeaPreview() {
    JellyTubeTheme {
        ResultSea(
            modifier = Modifier.fillMaxWidth().height(280.dp),
            growth = SeaCreatureGrowth(140),
            edge = SeaEdge.BOTTOM,
            contentPadding = PaddingValues(12.dp),
        )
    }
}
