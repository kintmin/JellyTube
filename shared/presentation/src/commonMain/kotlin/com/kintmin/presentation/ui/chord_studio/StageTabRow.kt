package com.kintmin.presentation.ui.chord_studio

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.musictheory.ChordKind
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.Stage

/** 단계를 차례와 상관없이 오간다. 아직 갈 수 없는 단계도 흐리게 두고, 누르면 까닭을 알린다. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StageTabRow(data: ChordStudioUiState, onSelect: (Stage) -> Unit, modifier: Modifier = Modifier) {
    val selectedIndex = data.stages.indexOfFirst { it == data.stage || it.isTuning && data.stage.isTuning }
    SecondaryTabRow(
        modifier = modifier,
        selectedTabIndex = selectedIndex,
        containerColor = MaterialTheme.colorScheme.surface,
        indicator = {
            TabRowDefaults.SecondaryIndicator(
                modifier = Modifier.tabIndicatorOffset(selectedIndex),
                color = MaterialTheme.colorScheme.tertiary,
            )
        },
    ) {
        data.stages.forEachIndexed { index, stage ->
            Tab(
                selected = index == selectedIndex,
                onClick = { onSelect(stage) },
                selectedContentColor = MaterialTheme.colorScheme.onSurface,
                unselectedContentColor = if (data.canGoTo(stage)) JellyTubeTheme.colors.contentMuted else JellyTubeTheme.colors.contentDisabled,
            ) {
                // 기본 글자 칸은 양옆을 넓게 비워, 가로의 좁은 기둥이나 큰 글자에서 이름이 잘린다.
                Box(modifier = Modifier.height(48.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = stage.tabLabel,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private val Stage.tabLabel: String
    get() = when (this) {
        Stage.CHOOSING, Stage.LINKING -> "화음"
        Stage.VARYING -> "변주"
        Stage.CHOOSING_TUNE, Stage.EDITING_TUNE -> "멜로디"
        Stage.ARRANGING -> "펼치기"
    }

@Preview
@Composable
private fun StageTabRowPreview() {
    val chords = ChordStudioUiState(stage = Stage.VARYING, progression = ChordProgression(ChordKind.MAJOR))
    val song = ChordStudioUiState().songOf(SongTheme.RAINY_WINDOW)
    JellyTubeTheme {
        Column {
            StageTabRow(data = chords, onSelect = {})
            StageTabRow(data = chords.copy(stage = Stage.EDITING_TUNE, progression = song.progression, tune = song.tune), onSelect = {})
        }
    }
}
