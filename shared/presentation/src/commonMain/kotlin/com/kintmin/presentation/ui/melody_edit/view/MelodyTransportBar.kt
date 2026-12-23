package com.kintmin.presentation.ui.melody_edit.view

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Merge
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
import com.kintmin.domain.melody_studio.model.MelodyNote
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

/** 듣는 자리에서 자르거나 붙이고, 고른 조각을 지운다. */
@Composable
internal fun MelodyAudioToolRow(
    data: MelodyEditUiState,
    sendIntent: (MelodyEditIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        TextButton(
            onClick = { sendIntent(MelodyEditIntent.OnClickSplitOrMerge) },
            enabled = data.canSplit || data.canMerge,
            colors = JellyTubeButtonColors.text(),
        ) {
            Icon(imageVector = if (data.canMerge) Icons.Rounded.Merge else Icons.Rounded.ContentCut, contentDescription = null)
            Text(modifier = Modifier.padding(start = 4.dp), text = if (data.canMerge) "병합" else "자르기")
        }
        TextButton(
            onClick = { sendIntent(MelodyEditIntent.OnClickDeleteClip) },
            enabled = data.selectedClipIndex != null,
            colors = JellyTubeButtonColors.text(),
        ) {
            Icon(imageVector = Icons.Rounded.DeleteOutline, contentDescription = null)
            Text(modifier = Modifier.padding(start = 4.dp), text = "조각 삭제")
        }
    }
}

/** 음표를 찍는 간격, 다음에 찍을 음표의 길이, 고른 음표 지우기. */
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
            Text(text = "간격", style = MaterialTheme.typography.labelMedium)
            MelodyGrid.entries.forEach { grid ->
                FilterChip(
                    selected = grid == data.grid,
                    onClick = { sendIntent(MelodyEditIntent.OnSelectGrid(grid)) },
                    label = { Text(grid.label) },
                    colors = JellyTubeChipDefaults.filterChipColors(),
                )
            }
        }
        if (data.openedLayer?.instrument?.isDrums == false) {
            Text(
                modifier = Modifier.padding(start = 8.dp),
                text = "새 음표 ${beatLabelOf(data.newNoteLengthTick)}",
                style = MaterialTheme.typography.labelMedium,
            )
        }
        IconButton(
            onClick = { sendIntent(MelodyEditIntent.OnClickDeleteNote) },
            enabled = data.selectedNoteIndex != null,
        ) {
            Icon(imageVector = Icons.Rounded.DeleteOutline, contentDescription = "고른 음표 지우기")
        }
    }
}

private fun beatLabelOf(tick: Int): String =
    "${(tick.toDouble() / MelodyNote.TICKS_PER_BEAT).toString().removeSuffix(".0")}박"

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
        MelodyNoteToolRow(modifier = Modifier.fillMaxWidth(), data = MelodyEditUiState.getMock().copy(openedLayerIndex = 0), sendIntent = {})
    }
}

@Preview
@Composable
private fun MelodyAudioToolRowPreview() {
    JellyTubeTheme {
        MelodyAudioToolRow(data = MelodyEditUiState.getMock().copy(openedLayerIndex = 2, selectedClipIndex = 0), sendIntent = {})
    }
}
