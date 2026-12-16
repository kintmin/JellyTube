package com.kintmin.presentation.ui.year_in_listening

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.designsystem.component.list.EmptyStateView
import com.kintmin.presentation.designsystem.component.list.SectionHeader
import com.kintmin.presentation.designsystem.component.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.designsystem.theme.screenHorizontalMargin
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun YearInListeningScreen(
    navigateToBack: () -> Unit,
) {
    val viewModel = koinViewModel<YearInListeningViewModel>()
    val uiState by viewModel.uiState.collectAsState()

    YearInListeningScreen(
        uiState = uiState,
        navigateToBack = navigateToBack,
        sendIntent = viewModel::sendIntent,
    )
}

@Composable
fun YearInListeningScreen(
    uiState: YearInListeningUiState,
    navigateToBack: () -> Unit,
    sendIntent: (YearInListeningIntent) -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { DetailTopAppBar(title = "연간 결산", onClickBack = navigateToBack) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding),
        ) {
            YearSelector(
                year = uiState.year,
                hasNextYear = uiState.hasNextYear,
                onClickPrevious = { sendIntent(YearInListeningIntent.OnClickPreviousYear) },
                onClickNext = { sendIntent(YearInListeningIntent.OnClickNextYear) },
            )

            when {
                uiState.isLoading -> Unit
                uiState.hasNoRecord -> EmptyStateView(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                    icon = Icons.Rounded.Equalizer,
                    title = "${uiState.year}년에 들은 기록이 없습니다",
                )
                else -> {
                    YearSummaryCard(
                        modifier = Modifier.padding(horizontal = screenHorizontalMargin, vertical = 8.dp),
                        uiState = uiState,
                    )

                    SectionHeader(text = "달마다 들은 시간", showDivider = true)
                    MonthlyListenedChart(
                        modifier = Modifier.padding(horizontal = screenHorizontalMargin, vertical = 8.dp),
                        listenedByMonth = uiState.listenedByMonth,
                    )

                    if (uiState.topAudioMedias.isNotEmpty()) {
                        SectionHeader(text = "많이 들은 곡", showDivider = true)
                        uiState.topAudioMedias.forEachIndexed { index, item -> YearTopItemView(rank = index + 1, item = item) }
                    }
                    if (uiState.topPlaylists.isNotEmpty()) {
                        SectionHeader(text = "오래 들은 플레이리스트", showDivider = true)
                        uiState.topPlaylists.forEachIndexed { index, item -> YearTopItemView(rank = index + 1, item = item) }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Preview
@Composable
private fun YearInListeningScreenPreview() {
    JellyTubeTheme {
        YearInListeningScreen(uiState = YearInListeningUiState.getMock(), navigateToBack = {}, sendIntent = {})
    }
}

@Preview
@Composable
private fun YearInListeningScreenEmptyPreview() {
    JellyTubeTheme {
        YearInListeningScreen(
            uiState = YearInListeningUiState(year = 2024, hasNextYear = true, isLoading = false),
            navigateToBack = {},
            sendIntent = {},
        )
    }
}
