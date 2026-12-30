package com.kintmin.presentation.ui.main.music_lab

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.ear_training.rule.ABSOLUTE_PITCH_QUESTION_COUNT
import com.kintmin.presentation.component.core.list.ActionRowNavigateIcon
import com.kintmin.presentation.layout.SideColumnWidth
import com.kintmin.presentation.layout.isLandscapeWindow
import com.kintmin.presentation.ui.ear_training.absolute_pitch.ABSOLUTE_PITCH_NAME
import com.kintmin.presentation.ui.ear_training.arcade.arcadeBestText
import com.kintmin.presentation.ui.ear_training.training.TRAINING_INTRODUCTION
import com.kintmin.presentation.ui.ear_training.training.entryText
import org.koin.compose.viewmodel.koinViewModel

private val CARD_GAP = 12.dp

@Composable
fun MusicLabView(
    navigateToSeaCreature: (SeaCreatureGrowth) -> Unit,
    navigateToArcade: () -> Unit,
    navigateToArcadeRun: () -> Unit,
    navigateToTraining: () -> Unit,
    navigateToAbsolutePitch: () -> Unit,
    navigateToEarTraining: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = koinViewModel<MusicLabViewModel>()
    // 가려진 동안 날이 바뀌면 오늘 할 연습이 달라진다. 다시 보일 때 새로 읽게 한다.
    val data by viewModel.uiState.collectAsStateWithLifecycle()
    MusicLabView(
        modifier = modifier,
        data = data,
        navigateToSeaCreature = navigateToSeaCreature,
        navigateToArcade = navigateToArcade,
        navigateToArcadeRun = navigateToArcadeRun,
        navigateToTraining = navigateToTraining,
        navigateToAbsolutePitch = navigateToAbsolutePitch,
        navigateToEarTraining = navigateToEarTraining,
    )
}

@Composable
fun MusicLabView(
    data: MusicLabUiState,
    navigateToSeaCreature: (SeaCreatureGrowth) -> Unit,
    navigateToArcade: () -> Unit,
    navigateToArcadeRun: () -> Unit,
    navigateToTraining: () -> Unit,
    navigateToAbsolutePitch: () -> Unit,
    navigateToEarTraining: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentModifier = modifier
        .verticalScroll(rememberScrollState())
        .padding(horizontal = screenHorizontalMargin)
        .padding(top = 8.dp, bottom = 24.dp)
    val seaCreature = @Composable { cardModifier: Modifier ->
        SeaCreatureCard(
            modifier = cardModifier,
            growth = data.growth,
            achievements = data.achievements,
            onClick = navigateToSeaCreature,
        )
    }
    val places = @Composable {
        EntryCard(
            modifier = Modifier.fillMaxWidth(),
            icon = Icons.Rounded.SportsEsports,
            title = "아케이드",
            description = data.arcadeBest?.let(::arcadeBestText) ?: "소리를 듣고 바로 답해 보세요",
            onClick = navigateToArcade,
            trailing = {
                OutlinedButton(onClick = navigateToArcadeRun, colors = JellyTubeButtonColors.secondary()) {
                    Text(text = "시작", maxLines = 1)
                }
            },
        )
        EntryCard(
            modifier = Modifier.fillMaxWidth(),
            icon = Icons.Rounded.School,
            title = "트레이닝",
            description = data.training?.entryText ?: TRAINING_INTRODUCTION,
            onClick = navigateToTraining,
            trailing = { ActionRowNavigateIcon(contentDescription = null) },
        )
        EntryCard(
            modifier = Modifier.fillMaxWidth(),
            icon = Icons.Rounded.MusicNote,
            title = ABSOLUTE_PITCH_NAME,
            description = "음 ${ABSOLUTE_PITCH_QUESTION_COUNT}개로 재미 삼아 알아봅니다",
            onClick = navigateToAbsolutePitch,
            trailing = { ActionRowNavigateIcon(contentDescription = null) },
        )
        EntryCard(
            modifier = Modifier.fillMaxWidth(),
            icon = Icons.Rounded.Hearing,
            title = "자유 연습",
            description = "원하는 것만 골라 풀어 봅니다",
            onClick = navigateToEarTraining,
            trailing = { ActionRowNavigateIcon(contentDescription = null) },
        )
    }
    if (isLandscapeWindow()) {
        Row(modifier = contentModifier, horizontalArrangement = Arrangement.spacedBy(CARD_GAP)) {
            seaCreature(Modifier.width(SideColumnWidth))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(CARD_GAP)) { places() }
        }
    } else {
        Column(modifier = contentModifier, verticalArrangement = Arrangement.spacedBy(CARD_GAP)) {
            seaCreature(Modifier.fillMaxWidth())
            places()
        }
    }
}

@Preview
@Composable
private fun MusicLabViewPreview() {
    JellyTubeTheme {
        MusicLabView(
            data = MusicLabUiState(growth = SeaCreatureGrowth(lengthMillimeters = 73), arcadeBest = 12),
            navigateToSeaCreature = {},
            navigateToArcade = {},
            navigateToArcadeRun = {},
            navigateToTraining = {},
            navigateToAbsolutePitch = {},
            navigateToEarTraining = {},
        )
    }
}
