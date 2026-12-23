package com.kintmin.presentation.ui.melody_edit.view

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.component.JellyTubeChipDefaults
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.extension.to_hh_colon_mm_colon_ss
import com.kintmin.presentation.ui.karaoke_pitch.view.KaraokePitchPlayPauseButton
import com.kintmin.presentation.ui.melody_edit.MelodyEditIntent
import com.kintmin.presentation.ui.melody_edit.MelodyEditUiState
import com.kintmin.presentation.ui.melody_edit.MelodyGrid
import kotlin.time.Duration.Companion.milliseconds

/** 재생과 빠르기. */
@Composable
internal fun MelodyTransportBar(
    data: MelodyEditUiState,
    onClickBpm: () -> Unit,
    sendIntent: (MelodyEditIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KaraokePitchPlayPauseButton(
            isPlaying = data.isPlaying,
            onClick = { sendIntent(MelodyEditIntent.OnClickPlayPause) },
        )
        Text(
            text = data.positionMs.milliseconds.to_hh_colon_mm_colon_ss(),
            style = MaterialTheme.typography.labelLarge,
        )
        TextButton(onClick = onClickBpm, colors = JellyTubeButtonColors.text()) {
            Text("BPM ${data.score.bpm}")
        }
    }
}

/** 음표를 찍는 간격과 고른 음표 지우기. */
@Composable
internal fun MelodyNoteToolRow(
    data: MelodyEditUiState,
    sendIntent: (MelodyEditIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = "음표 길이", style = MaterialTheme.typography.labelMedium)
            MelodyGrid.entries.forEach { grid ->
                FilterChip(
                    selected = grid == data.grid,
                    onClick = { sendIntent(MelodyEditIntent.OnSelectGrid(grid)) },
                    label = { Text(grid.label) },
                    colors = JellyTubeChipDefaults.filterChipColors(),
                )
            }
        }
        IconButton(
            onClick = { sendIntent(MelodyEditIntent.OnClickDeleteNote) },
            enabled = data.selectedNoteIndex != null,
        ) {
            Icon(imageVector = Icons.Rounded.DeleteOutline, contentDescription = "고른 음표 지우기")
        }
    }
}

@Preview
@Composable
private fun MelodyTransportBarPreview() {
    JellyTubeTheme {
        MelodyTransportBar(data = MelodyEditUiState.getMock(), onClickBpm = {}, sendIntent = {})
    }
}

@Preview
@Composable
private fun MelodyNoteToolRowPreview() {
    JellyTubeTheme {
        MelodyNoteToolRow(modifier = Modifier.fillMaxWidth(), data = MelodyEditUiState.getMock(), sendIntent = {})
    }
}
