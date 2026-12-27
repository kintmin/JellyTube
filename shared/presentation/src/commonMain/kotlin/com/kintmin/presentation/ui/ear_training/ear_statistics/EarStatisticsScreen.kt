package com.kintmin.presentation.ui.ear_training.ear_statistics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.ear_training.model.EarStatistics
import com.kintmin.domain.ear_training.model.SoundKind
import com.kintmin.domain.ear_training.model.SoundStatistics
import com.kintmin.domain.ear_training.model.WeeklyAnswers
import com.kintmin.domain.ear_training.rule.STATISTICS_WEEKS
import com.kintmin.presentation.component.core.OptionChips
import com.kintmin.presentation.component.core.list.EmptyStateView
import com.kintmin.presentation.component.core.list.SectionHeader
import com.kintmin.presentation.component.core.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.ui.ear_training.common.label
import com.kintmin.presentation.ui.ear_training.ear_statistics.view.AnswerTimesView
import com.kintmin.presentation.ui.ear_training.ear_statistics.view.ConfusionTableView
import com.kintmin.presentation.ui.ear_training.ear_statistics.view.WeeklyAccuracyView
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun EarStatisticsScreen(navigateToBack: () -> Unit) {
    val viewModel = koinViewModel<EarStatisticsViewModel>()
    val data by viewModel.uiState.collectAsStateWithLifecycle()
    EarStatisticsScreen(navigateToBack = navigateToBack, data = data, sendIntent = viewModel::sendIntent)
}

@Composable
fun EarStatisticsScreen(navigateToBack: () -> Unit, data: EarStatisticsUiState, sendIntent: (EarStatisticsIntent) -> Unit) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { DetailTopAppBar(title = "통계", onClickBack = navigateToBack) },
    ) { innerPadding ->
        val statistics = data.statistics ?: return@Scaffold
        val shown = data.shown
        if (shown == null) {
            EmptyStateView(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                icon = Icons.Rounded.BarChart,
                title = "아직 통계가 없습니다",
                description = "아케이드와 트레이닝에서 듣고 고른 답이 여기에 모입니다.",
            )
            return@Scaffold
        }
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
                .padding(top = 8.dp, bottom = innerPadding.calculateBottomPadding() + 24.dp),
        ) {
            KindChips(
                kinds = statistics.map { it.kind },
                selected = shown.kind,
                onSelect = { sendIntent(EarStatisticsIntent.OnSelectKind(it)) },
            )
            StatisticsSection(title = "무엇을 무엇으로 들었나", description = shown.confusionText) { ConfusionTableView(shown) }
            StatisticsSection(
                title = "답하는 데 걸린 시간",
                description = "문제가 울리기 시작해서 답을 낼 때까지 보통 걸린 시간입니다. 오래 걸린 소리부터 놓았습니다.",
            ) { AnswerTimesView(shown) }
            StatisticsSection(title = "주마다 맞힌 비율") { WeeklyAccuracyView(shown.weeks) }
        }
    }
}

@Composable
private fun KindChips(kinds: List<SoundKind>, selected: SoundKind, onSelect: (SoundKind) -> Unit) {
    Column(modifier = Modifier.padding(horizontal = screenHorizontalMargin)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OptionChips(options = kinds, selected = selected, labelOf = { it.label }, onSelect = onSelect)
        }
        Text(
            modifier = Modifier.padding(top = 4.dp),
            text = "최근 ${STATISTICS_WEEKS}주 동안 답한 것입니다.",
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun StatisticsSection(title: String, description: String? = null, content: @Composable () -> Unit) {
    SectionHeader(text = title, showDivider = true)
    Column(
        modifier = Modifier.padding(horizontal = screenHorizontalMargin),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (description != null) Text(text = description, style = MaterialTheme.typography.bodyMedium)
        content()
    }
}

@Preview
@Composable
private fun EarStatisticsScreenPreview() {
    JellyTubeTheme {
        EarStatisticsScreen(
            navigateToBack = {},
            data = EarStatisticsUiState(
                listOf(
                    EarStatistics(
                        kind = SoundKind.INTERVAL,
                        sounds = listOf(
                            SoundStatistics("PERFECT_FOURTH", mapOf("PERFECT_FOURTH" to 15, "PERFECT_FIFTH" to 5), 4_800),
                            SoundStatistics("PERFECT_FIFTH", mapOf("PERFECT_FIFTH" to 20, "PERFECT_FOURTH" to 2), 3_100),
                        ),
                        weeks = (7 downTo 0).map { WeeklyAnswers(weeksAgo = it, answerCount = it % 3 * 10, correctCount = it % 3 * 7) },
                    ),
                ),
            ),
            sendIntent = {},
        )
    }
}

@Preview
@Composable
private fun KindChipsPreview() {
    JellyTubeTheme { KindChips(kinds = SoundKind.entries, selected = SoundKind.INTERVAL, onSelect = {}) }
}

@Preview
@Composable
private fun StatisticsSectionPreview() {
    JellyTubeTheme { Column { StatisticsSection(title = "주마다 맞힌 비율", description = "설명") {} } }
}
