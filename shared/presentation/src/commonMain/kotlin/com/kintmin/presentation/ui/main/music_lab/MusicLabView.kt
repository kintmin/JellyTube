package com.kintmin.presentation.ui.main.music_lab

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.presentation.component.core.card.NavigateCard

@Composable
fun MusicLabView(
    navigateToEarTraining: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = screenHorizontalMargin)
            .padding(top = 8.dp, bottom = 24.dp),
    ) {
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
        MusicLabView(navigateToEarTraining = {})
    }
}
