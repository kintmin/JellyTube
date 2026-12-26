package com.kintmin.presentation.ui.main.music_lab

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.presentation.component.core.card.NavigateCard
import com.kintmin.presentation.component.core.card.StartCard
import com.kintmin.presentation.ui.ear_training.arcade.arcadeBestText
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun MusicLabView(
    navigateToArcade: () -> Unit,
    navigateToArcadeRun: () -> Unit,
    navigateToEarTraining: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = koinViewModel<MusicLabViewModel>()
    val data by viewModel.uiState.collectAsState()
    MusicLabView(
        modifier = modifier,
        data = data,
        navigateToArcade = navigateToArcade,
        navigateToArcadeRun = navigateToArcadeRun,
        navigateToEarTraining = navigateToEarTraining,
    )
}

@Composable
fun MusicLabView(
    data: MusicLabUiState,
    navigateToArcade: () -> Unit,
    navigateToArcadeRun: () -> Unit,
    navigateToEarTraining: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = screenHorizontalMargin)
            .padding(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        StartCard(
            title = "아케이드",
            description = "소리를 듣고 바로 답해 보세요",
            startText = "한 판 시작",
            note = data.arcadeBest?.let(::arcadeBestText),
            onClickStart = navigateToArcadeRun,
            onClick = navigateToArcade,
        )
        NavigateCard(
            icon = Icons.Rounded.Hearing,
            title = "자유 연습",
            description = "음, 화음, 멜로디, 리듬 가운데 원하는 것만 골라 풀어 봅니다",
            onClick = navigateToEarTraining,
        )
    }
}

@Preview
@Composable
private fun MusicLabViewPreview() {
    JellyTubeTheme {
        MusicLabView(
            data = MusicLabUiState(arcadeBest = 12),
            navigateToArcade = {},
            navigateToArcadeRun = {},
            navigateToEarTraining = {},
        )
    }
}
