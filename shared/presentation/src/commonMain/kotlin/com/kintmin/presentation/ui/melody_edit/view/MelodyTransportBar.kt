package com.kintmin.presentation.ui.melody_edit.view

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Merge
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.component.JellyTubeChipDefaults
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.extension.beatLabelOf
import com.kintmin.presentation.extension.to_hh_colon_mm_colon_ss
import com.kintmin.presentation.ui.karaoke_pitch.view.KaraokePitchPlayPauseButton
import com.kintmin.presentation.ui.melody_edit.MelodyEditIntent
import com.kintmin.presentation.ui.melody_edit.MelodyEditUiState
import com.kintmin.presentation.ui.melody_edit.MelodyGrid
import kotlin.time.Duration.Companion.milliseconds

/** 재생과 빠르기, 박자, [hasAddChords] 면 재생선이 있는 자리에 화음 붙이기. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MelodyTransportBar(
    data: MelodyEditUiState,
    hasAddChords: Boolean,
    onClickTempo: () -> Unit,
    sendIntent: (MelodyEditIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        KaraokePitchPlayPauseButton(
            isPlaying = data.isPlaying,
            onClick = { sendIntent(MelodyEditIntent.OnClickPlayPause) },
        )
        Text(
            text = data.positionMs.milliseconds.to_hh_colon_mm_colon_ss(),
            style = MaterialTheme.typography.labelLarge,
        )
        TextButton(onClick = onClickTempo, colors = JellyTubeButtonColors.text()) {
            Text("BPM ${data.score.bpm}, ${data.score.beatsPerBar}박")
        }
        if (hasAddChords) MelodyAddChordsButton(data = data, sendIntent = sendIntent)
    }
}

@Composable
internal fun MelodyAddChordsButton(data: MelodyEditUiState, sendIntent: (MelodyEditIntent) -> Unit) {
    TextButton(
        onClick = { sendIntent(MelodyEditIntent.OnClickAddChords) },
        enabled = !data.isLoading,
        colors = JellyTubeButtonColors.text(),
    ) {
        Text("화음 붙이기")
    }
}

/** 듣는 자리에서 자르거나 붙이고, 고른 조각을 지운다. 고른 음원이 온전히 들리지 않으면 고칠 버튼도 둔다. */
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
        MelodyAudioFixButton(
            problem = data.selectedAudioLayer?.let(data::problemOf),
            layerIndex = data.selectedAudioLayerIndex,
            isAddingAudio = data.isAddingAudio,
            sendIntent = sendIntent,
        )
    }
}

/** 음표를 찍는 간격과 다음에 찍을 음표의 길이, 고른 음표에 하는 일. */
@Composable
internal fun MelodyNoteToolRow(
    data: MelodyEditUiState,
    sendIntent: (MelodyEditIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedCount = data.selectedNoteIndices.size
    val scrollState = rememberScrollState()
    // 간격을 고르느라 옆으로 밀어 두었으면 새로 나온 단추가 보이지 않는다.
    LaunchedEffect(selectedCount > 1) { scrollState.animateScrollTo(0) }
    Row(
        modifier = modifier.padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f).horizontalScroll(scrollState),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (selectedCount > 1) {
                AssistChip(
                    onClick = { sendIntent(MelodyEditIntent.OnClickVaryNotes) },
                    label = { Text("음표 ${selectedCount}개 변주") },
                )
            }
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
        if (selectedCount <= 1 && data.openedLayer?.instrument?.isDrums == false) {
            Text(
                modifier = Modifier.padding(start = 8.dp),
                text = "새 음표 ${beatLabelOf(data.score.beatsIn(data.newNoteLengthTick))}",
                style = MaterialTheme.typography.labelMedium,
            )
        }
        IconButton(
            onClick = { sendIntent(MelodyEditIntent.OnClickDuplicateNotes) },
            enabled = selectedCount > 0,
        ) {
            Icon(imageVector = Icons.Rounded.ContentCopy, contentDescription = "고른 음표 복제")
        }
        IconButton(
            onClick = { sendIntent(MelodyEditIntent.OnClickDeleteNotes) },
            enabled = selectedCount > 0,
        ) {
            Icon(imageVector = Icons.Rounded.DeleteOutline, contentDescription = "고른 음표 지우기")
        }
    }
}

/** 길게 누르기는 눈에 보이지 않아 쓰는 법을 적어 둔다. */
@Composable
internal fun MelodyNoteSelectHint(modifier: Modifier = Modifier) {
    Text(
        modifier = modifier.padding(horizontal = 16.dp),
        text = "빈칸을 길게 누른 채 끌면 여러 음표를 고릅니다.",
        style = MaterialTheme.typography.bodySmall,
        color = JellyTubeTheme.colors.contentMuted,
    )
}

/** 꾹 누르기도 눈에 보이지 않는다. 고른 음원이 온전히 들리지 않으면 그 이유가 먼저다. */
@Composable
internal fun MelodyAudioHint(data: MelodyEditUiState, modifier: Modifier = Modifier) {
    val layer = data.selectedAudioLayer
    Text(
        modifier = modifier.padding(horizontal = 16.dp),
        text = when {
            layer == null -> "음원 조각을 누르면 자르고 옮길 수 있습니다."
            else -> data.problemOf(layer)?.message
                ?: "조각을 꾹 눌러 옮기고, 고른 조각의 끝을 끌어 길이를 바꿉니다. 자르기는 재생선 자리에서 합니다."
        },
        style = MaterialTheme.typography.bodySmall,
        color = JellyTubeTheme.colors.contentMuted,
    )
}

@Preview
@Composable
private fun MelodyTransportBarPreview() {
    JellyTubeTheme {
        MelodyTransportBar(data = MelodyEditUiState.getMock(), hasAddChords = true, onClickTempo = {}, sendIntent = {})
    }
}

@Preview
@Composable
private fun MelodyAddChordsButtonPreview() {
    JellyTubeTheme { MelodyAddChordsButton(data = MelodyEditUiState.getMock(), sendIntent = {}) }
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
private fun MelodyNoteSelectHintPreview() {
    JellyTubeTheme { MelodyNoteSelectHint() }
}

@Preview
@Composable
private fun MelodyAudioToolRowPreview() {
    JellyTubeTheme {
        MelodyAudioToolRow(data = MelodyEditUiState.getMock().copy(selectedAudioLayerIndex = 3), sendIntent = {})
    }
}

@Preview
@Composable
private fun MelodyAudioHintPreview() {
    JellyTubeTheme { MelodyAudioHint(data = MelodyEditUiState.getMock()) }
}
